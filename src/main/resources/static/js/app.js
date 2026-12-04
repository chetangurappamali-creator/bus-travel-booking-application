const API_URL = '/api/v1/bus-bookings';
const BUS_API_URL = '/api/v1/buses';

const $ = (id) => document.getElementById(id);
const form = $('bookingForm');
let allBookings = [];
let buses = [];
let occupiedSeats = new Set();
let restrictedSeats = new Set();
let seatRequestId = 0;
let busRequestId = 0;
let seatAvailabilityReady = false;
let editOriginalDate = '';   // date of the booking being edited
let editOriginalGender = '';

// ---------- validation patterns (same rules as the server) ----------
const NAME_RE = /^\p{L}[\p{L} .'-]*$/u;      // letters only, no digits
const CITY_RE = /^\p{L}[\p{L} .-]*$/u;       // letters only, no digits
const BUS_RE = /^[A-Za-z0-9][A-Za-z0-9 -]*$/;

// ---------- city list for autocomplete ----------
const CITIES = [
  'Adoni','Agra','Ahmedabad','Ajmer','Alappuzha','Aland','Alnavar','Amaravati','Amritsar','Anantapur','Arsikere','Aurangabad',
  'Badami','Bagalkote','Bagepalli','Bailhongal','Ballari','Bangalore','Bantwal','Bapatla','Basavakalyan','Belagavi','Belgaum',
  'Bellary','Bellare','Bengaluru','Bhadravati','Bhatkal','Bhopal','Bhubaneswar','Bidar','Bijapur','Byndoor',
  'Chamarajanagar','Chandigarh','Channapatna','Chennai','Chikkaballapur','Chikkamagaluru','Chikmagalur','Chitradurga','Coimbatore','Coorg','Cuddalore',
  'Davangere','Dandeli','Dehradun','Delhi','Dharwad','Dharmasthala','Dindigul',
  'Erode','Ernakulam',
  'Gadag','Gangavathi','Gokarna','Goa','Gokak','Guntur','Gulbarga','Guwahati',
  'Hampi','Harihar','Hassan','Haveri','Hosapete','Hosur','Hubballi','Hubli','Hunsur','Hyderabad',
  'Indore','Ilkal',
  'Jaipur','Jamkhandi','Jodhpur',
  'Kalaburagi','Kannur','Kanyakumari','Karwar','Kasaragod','Kochi','Kodagu','Kolar','Kolhapur','Kollam','Kolkata','Koppal','Kota','Kozhikode','Kudremukh','Kumta','Kundapura',
  'Lucknow','Lonavala',
  'Madikeri','Madurai','Malpe','Malvan','Mandya','Mangalore','Mangaluru','Manipal','Margao','Mudabidri','Mudhol','Mumbai','Munnar','Mysore','Mysuru',
  'Nagpur','Nanjangud','Nashik','Nellore','Nipani',
  'Panaji','Pandharpur','Patna','Pondicherry','Puttur','Pune',
  'Raichur','Rajkot','Ramanagara','Ranebennur','Ratnagiri',
  'Sagara','Salem','Satara','Shimoga','Shivamogga','Shirdi','Sirsi','Solapur','Sringeri','Srirangapatna','Sullia','Surat','Surathkal',
  'Tirupati','Tiruchirappalli','Thiruvananthapuram','Thrissur','Tumakuru','Tumkur','Tirthahalli',
  'Udupi','Ujire','Ullal',
  'Vijayapura','Vijayawada','Visakhapatnam','Vellore',
  'Yadgir','Yellapur','Yelahanka'
];
const POPULAR = [
  'Bangalore','Bengaluru','Belagavi','Ballari','Bagalkote','Badami','Bidar',
  'Mangalore','Mangaluru','Mysore','Mysuru','Udupi','Hubballi','Dharwad','Shivamogga',
  'Kalaburagi','Vijayapura','Goa','Hyderabad','Chennai','Mumbai','Pune','Kochi','Delhi'
];

// ---------- helpers ----------
function todayStr() {
  const d = new Date();
  const m = String(d.getMonth() + 1).padStart(2, '0');
  const day = String(d.getDate()).padStart(2, '0');
  return `${d.getFullYear()}-${m}-${day}`;
}

function escapeHtml(v) {
  return String(v ?? '').replace(/[&<>"']/g, (c) =>
    ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
}

function showAlert(message, type = 'success') {
  const box = $('alertBox');
  box.innerHTML = `<div class="alert alert-${type} alert-dismissible fade show" role="alert">
      ${escapeHtml(message)}<button type="button" class="btn-close" data-bs-dismiss="alert"></button></div>`;
  window.scrollTo({ top: 0, behavior: 'smooth' });
  setTimeout(() => { box.innerHTML = ''; }, 6000);
}

function setLoading(on) { $('loader').style.display = on ? 'inline-block' : 'none'; }

function selectedBus() {
  const number = $('busNumber').value.toUpperCase();
  return buses.find((bus) => bus.busNumber.toUpperCase() === number);
}

function selectedPassengerGender() {
  const selected = form.querySelector('input[name="passengerGender"]:checked');
  return selected ? selected.value : '';
}

function refreshFareDisplay() {
  const bus = selectedBus();
  $('ticketFare').value = bus ? Number(bus.farePerSeat).toFixed(2) : '';
}

function renderSeatMap() {
  const map = $('seatMap');
  map.replaceChildren();
  const selected = Number($('seatNumber').value);

  for (let rowNumber = 0; rowNumber < 13; rowNumber += 1) {
    const row = document.createElement('div');
    row.className = 'seat-row';
    const left = document.createElement('div');
    left.className = 'seat-pair';
    const aisle = document.createElement('div');
    aisle.className = 'seat-aisle';
    aisle.setAttribute('aria-hidden', 'true');
    const right = document.createElement('div');
    right.className = 'seat-pair';

    for (let position = 1; position <= 4; position += 1) {
      const number = rowNumber * 4 + position;
      if (number > 50) continue;
      const button = document.createElement('button');
      const booked = occupiedSeats.has(number);
      const genderRestricted = restrictedSeats.has(number);
      button.type = 'button';
      button.className = `seat-button${booked ? ' booked' : genderRestricted ? ' gender-restricted' : number === selected ? ' selected' : ''}`;
      button.textContent = String(number);
      button.setAttribute('aria-label', `Seat ${number}${booked ? ', booked' : genderRestricted ? ', reserved by the adjacent passenger gender rule' : number === selected ? ', selected' : ', available'}`);
      button.setAttribute('aria-pressed', String(number === selected));
      button.title = booked ? 'Already booked' : genderRestricted ? "Reserved for a passenger of the adjacent passenger's gender" : `Select seat ${number}`;
      button.disabled = booked || genderRestricted;
      (position <= 2 ? left : right).appendChild(button);
    }

    row.append(left, aisle, right);
    map.appendChild(row);
  }
}

async function refreshSeatMap() {
  const requestId = ++seatRequestId;
  const bus = $('busNumber').value;
  const travelDate = $('travelDate').value;
  occupiedSeats = new Set();
  restrictedSeats = new Set();
  seatAvailabilityReady = false;
  $('seatMap').replaceChildren();
  $('seatStatus').classList.remove('text-danger');

  if (!bus || !travelDate) {
    $('seatStatus').textContent = 'Choose a travel date and bus to view seats.';
    return;
  }

  const passengerGender = selectedPassengerGender();
  const preservingLegacyGender = $('bookingId').value && !editOriginalGender;
  if (!passengerGender && !preservingLegacyGender) {
    $('seatStatus').textContent = 'Choose Male or Female to see compatible seats.';
    return;
  }

  $('seatStatus').textContent = 'Loading seat availability...';
  const params = new URLSearchParams({ busNumber: bus, travelDate });
  if ($('bookingId').value) params.set('excludeBookingId', $('bookingId').value);

  try {
    const endpoint = passengerGender ? '/seats/availability' : '/seats';
    if (passengerGender) params.set('passengerGender', passengerGender);
    const availability = await apiRequest(`${API_URL}${endpoint}?${params}`);
    if (requestId !== seatRequestId) return;
    occupiedSeats = new Set(passengerGender ? availability.occupiedSeats : availability);
    restrictedSeats = new Set(passengerGender ? availability.restrictedSeats : []);
    seatAvailabilityReady = true;
    $('seatStatus').textContent = passengerGender
      ? `${50 - occupiedSeats.size - restrictedSeats.size} seats available · ${occupiedSeats.size} booked · ${restrictedSeats.size} reserved by gender rule`
      : `${50 - occupiedSeats.size} seats available · ${occupiedSeats.size} booked`;
    renderSeatMap();
  } catch (error) {
    if (requestId !== seatRequestId) return;
    $('seatStatus').textContent = `Could not load seats: ${error.message}`;
    $('seatStatus').classList.add('text-danger');
  }
}

/** Calls the API. Handles 204 (no body) and JSON error bodies. */
async function apiRequest(url, options = {}) {
  const response = await fetch(url, options);
  if (response.status === 204) return null;
  let data = null;
  const text = await response.text();
  if (text) { try { data = JSON.parse(text); } catch (e) { data = null; } }
  if (!response.ok) {
    let msg = (data && data.message) || `Request failed (HTTP ${response.status})`;
    if (data && data.details) msg += ': ' + Object.values(data.details).join('; ');
    throw new Error(msg);
  }
  return data;
}

// ---------- block invalid characters while typing ----------
function restrictInput(id, removeRegex) {
  const el = $(id);
  el.addEventListener('input', () => {
    const cleaned = el.value.replace(removeRegex, '');
    if (cleaned !== el.value) el.value = cleaned;
  });
}
const NOT_NAME_CHARS = /[^\p{L} .'-]/gu;   // digits & symbols removed
const NOT_CITY_CHARS = /[^\p{L} .-]/gu;
const NOT_BUS_CHARS = /[^A-Za-z0-9 -]/g;

['passengerName', 'rPassenger'].forEach((id) => restrictInput(id, NOT_NAME_CHARS));
['source', 'destination', 'rSource', 'rDest'].forEach((id) => restrictInput(id, NOT_CITY_CHARS));
restrictInput('fareBusNumber', NOT_BUS_CHARS);

// ---------- city autocomplete ----------
function attachAutocomplete(id) {
  const input = $(id);
  const list = document.createElement('div');
  list.className = 'ac-list';
  list.style.display = 'none';
  input.parentElement.appendChild(list);
  input.setAttribute('autocomplete', 'off');

  let items = [];
  let active = -1;

  const hide = () => { list.style.display = 'none'; active = -1; };

  const rank = (a, b) =>
    (POPULAR.includes(b) - POPULAR.includes(a)) || a.localeCompare(b);

  function render() {
    const q = input.value.trim().toLowerCase();
    if (!q) { hide(); return; }
    const starts = CITIES.filter((c) => c.toLowerCase().startsWith(q)).sort(rank);
    const contains = CITIES.filter((c) => !c.toLowerCase().startsWith(q) && c.toLowerCase().includes(q)).sort(rank);
    items = [...starts, ...contains].slice(0, 15);
    if (!items.length || (items.length === 1 && items[0].toLowerCase() === q)) { hide(); return; }
    list.innerHTML = items.map((c, i) => {
      const label = c.toLowerCase().startsWith(q)
        ? `<strong>${c.slice(0, q.length)}</strong>${c.slice(q.length)}`
        : c;
      return `<div class="ac-item" data-i="${i}">${label}</div>`;
    }).join('');
    list.style.display = 'block';
    active = -1;
  }

  function setActive(n) {
    const nodes = list.querySelectorAll('.ac-item');
    nodes.forEach((x) => x.classList.remove('active'));
    if (n >= 0 && nodes[n]) {
      nodes[n].classList.add('active');
      nodes[n].scrollIntoView({ block: 'nearest' });
    }
    active = n;
  }

  function choose(city) {
    input.value = city;
    input.classList.remove('is-invalid');
    hide();
  }

  input.addEventListener('input', render);
  input.addEventListener('focus', render);
  input.addEventListener('blur', hide);

  // mousedown (not click) so it fires before the input loses focus
  list.addEventListener('mousedown', (e) => {
    e.preventDefault();
    const row = e.target.closest('.ac-item');
    if (row) choose(items[Number(row.dataset.i)]);
  });

  input.addEventListener('keydown', (e) => {
    const open = list.style.display === 'block';
    if (e.key === 'ArrowDown') {
      e.preventDefault();
      if (!open) render();
      if (items.length) setActive((active + 1) % items.length);
    } else if (e.key === 'ArrowUp') {
      e.preventDefault();
      if (items.length) setActive((active - 1 + items.length) % items.length);
    } else if (e.key === 'Enter' && open && active >= 0) {
      e.preventDefault();          // report handler below ignores this Enter
      choose(items[active]);
    } else if (e.key === 'Escape') {
      hide();
    }
  });
}
['source', 'destination', 'rSource', 'rDest'].forEach(attachAutocomplete);

// ---------- rendering ----------
function renderTable(list, emptyMsg = 'No bookings found.') {
  const body = $('bookingTableBody');
  if (!list.length) {
    body.innerHTML = `<tr><td colspan="10" class="text-center text-muted py-4">${escapeHtml(emptyMsg)}</td></tr>`;
    return;
  }
  body.innerHTML = list.map((b) => `
    <tr>
      <td>${b.bookingId}</td>
      <td>${escapeHtml(b.passengerName)}</td>
      <td>${escapeHtml(b.busNumber)}</td>
      <td>${escapeHtml(b.source)}</td>
      <td>${escapeHtml(b.destination)}</td>
      <td>${b.passengerGender === 'MALE' ? 'Male' : b.passengerGender === 'FEMALE' ? 'Female' : 'Not recorded'}</td>
      <td>${escapeHtml(b.travelDate)}</td>
      <td>${b.seatNumber}</td>
      <td>${Number(b.ticketFare).toFixed(2)}</td>
      <td class="text-nowrap">
        <button class="btn btn-sm btn-outline-primary" data-action="edit" data-id="${b.bookingId}">Edit</button>
        <button class="btn btn-sm btn-outline-danger" data-action="cancel" data-id="${b.bookingId}">Cancel</button>
      </td>
    </tr>`).join('');
}

function updateStats() {
  const today = todayStr();
  $('statTotal').textContent = allBookings.length;
  $('statToday').textContent = allBookings.filter((b) => b.travelDate === today).length;
  $('statUpcoming').textContent = allBookings.filter((b) => b.travelDate > today).length;
}

// ---------- data loading ----------
async function loadBuses(selectedBusNumber = $('busNumber').value) {
  const requestId = ++busRequestId;
  const select = $('busNumber');
  const travelDate = $('travelDate').value;
  buses = [];
  $('seatNumber').value = '';
  $('busAvailability').classList.remove('text-danger');
  select.value = '';
  select.disabled = true;
  refreshFareDisplay();
  refreshSeatMap();

  if (!travelDate) {
    select.innerHTML = '<option value="">Choose a travel date first</option>';
    $('busAvailability').textContent = 'Choose a travel date to check available buses.';
    await refreshSeatMap();
    return;
  }

  select.innerHTML = '<option value="">Checking availability…</option>';
  $('busAvailability').textContent = 'Checking live seat inventory for this date…';
  const params = new URLSearchParams({ travelDate });
  if ($('bookingId').value) params.set('excludeBookingId', $('bookingId').value);
  const passengerGender = selectedPassengerGender();
  if (passengerGender) params.set('passengerGender', passengerGender);

  try {
    const available = await apiRequest(`${BUS_API_URL}/available?${params}`);
    if (requestId !== busRequestId) return;
    buses = available;
    if (!buses.length) {
      select.innerHTML = '<option value="">No buses have seats available on this date</option>';
      $('busAvailability').textContent = 'No buses have available seats for the selected date.';
    } else {
      select.innerHTML = '<option value="">Select an available bus</option>' + buses.map((bus) =>
        `<option value="${escapeHtml(bus.busNumber)}">${escapeHtml(bus.busNumber)} · ₹${Number(bus.farePerSeat).toFixed(2)} · ${bus.availableSeats} seats left</option>`
      ).join('');
      $('busAvailability').textContent = `${buses.length} bus${buses.length === 1 ? '' : 'es'} available for this date.`;
      const match = buses.find((bus) => bus.busNumber.toUpperCase() === selectedBusNumber.toUpperCase());
      select.value = match ? match.busNumber : '';
      select.disabled = false;
    }
    refreshFareDisplay();
    await refreshSeatMap();
  } catch (error) {
    if (requestId !== busRequestId) return;
    select.innerHTML = '<option value="">Availability could not be loaded</option>';
    $('busAvailability').textContent = `Could not load buses: ${error.message}`;
    $('busAvailability').classList.add('text-danger');
    await refreshSeatMap();
    throw error;
  }
}

async function loadAll() {
  setLoading(true);
  try {
    allBookings = await apiRequest(API_URL);
    renderTable(allBookings);
    updateStats();
    $('tableTitle').textContent = `All Bookings (${allBookings.length})`;
  } catch (e) {
    showAlert(e.message, 'danger');
  } finally { setLoading(false); }
}

async function runReport(path, params, title, emptyMsg) {
  setLoading(true);
  try {
    const data = await apiRequest(`${API_URL}/reports/${path}?${new URLSearchParams(params)}`);
    $('tableTitle').textContent = `${title} (${data.length} found)`;
    renderTable(data, emptyMsg);
  } catch (e) {
    showAlert(e.message, 'danger');
  } finally { setLoading(false); }
}

// ---------- form ----------
function clearValidation() {
  form.querySelectorAll('.form-control, .form-select').forEach((el) => el.classList.remove('is-invalid'));
  $('seatStatus').classList.remove('text-danger');
  $('genderFeedback').hidden = true;
}

function validateForm() {
  clearValidation();
  let ok = true;
  const v = (id) => $(id).value.trim().replace(/\s+/g, ' ');

  function fail(id, msg) {
    const el = $(id);
    el.classList.add('is-invalid');
    const fb = el.parentElement.querySelector('.invalid-feedback');
    if (fb) fb.textContent = msg;
    ok = false;
  }

  // Passenger name: letters only
  if (!v('passengerName')) fail('passengerName', 'Passenger name is required.');
  else if (v('passengerName').length < 2 || !NAME_RE.test(v('passengerName')))
    fail('passengerName', 'Use letters only (no numbers), at least 2 characters.');

  const preservingLegacyGender = $('bookingId').value && !editOriginalGender;
  $('genderFeedback').hidden = Boolean(selectedPassengerGender() || preservingLegacyGender);
  if (!selectedPassengerGender() && !preservingLegacyGender) ok = false;

  // Bus number
  if (!selectedBus()) fail('busNumber', 'Select a bus with a configured fare.');

  // Source / destination: letters only
  if (!v('source')) fail('source', 'Source is required.');
  else if (!CITY_RE.test(v('source'))) fail('source', 'Use letters only (no numbers).');

  if (!v('destination')) fail('destination', 'Destination is required.');
  else if (!CITY_RE.test(v('destination'))) fail('destination', 'Use letters only (no numbers).');
  else if (v('source') && v('source').toLowerCase() === v('destination').toLowerCase())
    fail('destination', 'Source and destination must be different.');

  // Travel date: must be today or later (an old booking may keep its original date when edited)
  const keepingOldDate = $('bookingId').value && v('travelDate') === editOriginalDate;
  if (!v('travelDate'))
    fail('travelDate', 'Travel date is required.');
  else if (v('travelDate') < todayStr() && !keepingOldDate)
    fail('travelDate', 'Travel date must be today or later.');

  // Seat
  const seat = Number(v('seatNumber'));
  if (!v('seatNumber') || !Number.isInteger(seat) || seat < 1 || seat > 50
    || occupiedSeats.has(seat) || restrictedSeats.has(seat)) {
    $('seatStatus').textContent = 'Choose an available seat from the seat map.';
    $('seatStatus').classList.add('text-danger');
    ok = false;
  }
  if (!seatAvailabilityReady) {
    $('seatStatus').textContent = 'Seat availability is not ready. Check the bus and travel date, then try again.';
    $('seatStatus').classList.add('text-danger');
    ok = false;
  }

  if (!selectedBus() || !(Number(v('ticketFare')) > 0)) {
    $('ticketFare').classList.add('is-invalid');
    ok = false;
  }

  return ok;
}

function resetForm() {
  form.reset();
  clearValidation();
  $('bookingId').value = '';
  editOriginalDate = '';
  editOriginalGender = '';
  $('travelDate').min = todayStr();
  buses = [];
  restrictedSeats = new Set();
  $('busNumber').innerHTML = '<option value="">Choose a travel date first</option>';
  $('busNumber').disabled = true;
  $('busAvailability').textContent = 'Choose a travel date to check available buses.';
  $('formTitle').textContent = 'Create a booking';
  $('submitBtn').textContent = 'Confirm ticket';
  refreshFareDisplay();
  refreshSeatMap();
}

form.addEventListener('submit', async (e) => {
  e.preventDefault();
  if (!validateForm()) return;
  const clean = (id) => $(id).value.trim().replace(/\s+/g, ' ');
  const id = $('bookingId').value;
  const payload = {
    passengerName: clean('passengerName'),
    passengerGender: selectedPassengerGender() || null,
    busNumber: clean('busNumber'),
    source: clean('source'),
    destination: clean('destination'),
    travelDate: $('travelDate').value,
    seatNumber: Number($('seatNumber').value),
    ticketFare: Number($('ticketFare').value)
  };
  setLoading(true);
  try {
    await apiRequest(id ? `${API_URL}/${id}` : API_URL, {
      method: id ? 'PUT' : 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(payload)
    });
    showAlert(id ? 'Booking updated successfully.' : 'Ticket booked successfully.');
    resetForm();
    await loadAll();
  } catch (err) {
    showAlert(err.message, 'danger');
  } finally { setLoading(false); }
});

$('resetBtn').addEventListener('click', resetForm);

$('busNumber').addEventListener('change', () => {
  clearValidation();
  $('seatNumber').value = '';
  refreshFareDisplay();
  refreshSeatMap();
});

$('travelDate').addEventListener('change', () => {
  clearValidation();
  $('seatNumber').value = '';
  $('busNumber').value = '';
  loadBuses('').catch((error) => showAlert(error.message, 'danger'));
});

$('passengerGenderGroup').addEventListener('change', () => {
  clearValidation();
  $('seatNumber').value = '';
  loadBuses($('busNumber').value).catch((error) => showAlert(error.message, 'danger'));
});

$('seatMap').addEventListener('click', (event) => {
  const button = event.target.closest('.seat-button:not(:disabled)');
  if (!button) return;
  $('seatNumber').value = button.textContent;
  $('seatStatus').classList.remove('text-danger');
  renderSeatMap();
});

$('busFareModal').addEventListener('show.bs.modal', () => {
  $('fareBusNumber').value = $('busNumber').value;
  const bus = selectedBus();
  $('farePerSeat').value = bus ? Number(bus.farePerSeat).toFixed(2) : '';
});

$('busFareForm').addEventListener('submit', async (event) => {
  event.preventDefault();
  const number = $('fareBusNumber').value.trim().replace(/\s+/g, ' ');
  const fare = Number($('farePerSeat').value);
  $('fareBusNumber').classList.toggle('is-invalid', number.length < 4 || !BUS_RE.test(number));
  $('farePerSeat').classList.toggle('is-invalid', !(fare > 0));
  if (number.length < 4 || !BUS_RE.test(number) || !(fare > 0)) return;

  try {
    const saved = await apiRequest(BUS_API_URL, {
      method: 'PUT',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ busNumber: number, farePerSeat: fare })
    });
    await loadBuses(saved.busNumber);
    $('busFareForm').reset();
    $('fareBusNumber').classList.remove('is-invalid');
    $('farePerSeat').classList.remove('is-invalid');
    bootstrap.Modal.getOrCreateInstance($('busFareModal')).hide();
    showAlert(`Bus ${saved.busNumber} fare set to ₹${Number(saved.farePerSeat).toFixed(2)} per seat.`);
  } catch (error) {
    showAlert(error.message, 'danger');
  }
});

// ---------- table actions ----------
$('bookingTableBody').addEventListener('click', async (e) => {
  const btn = e.target.closest('button[data-action]');
  if (!btn) return;
  const id = btn.dataset.id;
  if (btn.dataset.action === 'edit') {
    try {
      const b = await apiRequest(`${API_URL}/${id}`);
      clearValidation();
      $('bookingId').value = b.bookingId;
      $('passengerName').value = b.passengerName;
      $('genderMale').checked = b.passengerGender === 'MALE';
      $('genderFemale').checked = b.passengerGender === 'FEMALE';
      editOriginalGender = b.passengerGender || '';
      $('source').value = b.source;
      $('destination').value = b.destination;
      editOriginalDate = b.travelDate;
      $('travelDate').removeAttribute('min');   // allow the old date while editing
      $('travelDate').value = b.travelDate;
      await loadBuses(b.busNumber);
      $('seatNumber').value = b.seatNumber;
      renderSeatMap();
      $('formTitle').textContent = `Edit booking #${b.bookingId}`;
      $('submitBtn').textContent = 'Update Ticket';
      $('bookingFormCard').scrollIntoView({ behavior: 'smooth' });
    } catch (err) { showAlert(err.message, 'danger'); }
  } else if (btn.dataset.action === 'cancel') {
    if (!confirm(`Cancel booking #${id}? This cannot be undone.`)) return;
    setLoading(true);
    try {
      const response = await fetch(`${API_URL}/${id}`, { method: 'DELETE' });
      if (!response.ok) {   // 204 has no body, so never call response.json() here
        let msg = `Cancel failed (HTTP ${response.status})`;
        try { msg = (await response.json()).message || msg; } catch (x) { /* no body */ }
        throw new Error(msg);
      }
      showAlert(`Booking #${id} cancelled.`);
      if ($('bookingId').value === id) resetForm();
      await loadAll();
    } catch (err) {
      showAlert(err.message, 'danger');
    } finally { setLoading(false); }
  }
});

// ---------- reports ----------
function doRouteReport() {
  const source = $('rSource').value.trim();
  const dest = $('rDest').value.trim();
  if (!source || !dest) return showAlert('Enter both source and destination.', 'warning');
  runReport('route', { source, dest }, `Route: ${source} → ${dest}`, 'No bookings found for this route.');
}

function doDateReport() {
  const travelDate = $('rDate').value;
  if (!travelDate) return showAlert('Select a travel date.', 'warning');
  runReport('date', { travelDate }, `Travel date: ${travelDate}`, 'No bookings found for this date.');
}

function doPassengerReport() {
  const passengerName = $('rPassenger').value.trim();
  if (!passengerName) return showAlert('Enter a passenger name.', 'warning');
  runReport('passenger', { passengerName }, `Passenger: ${passengerName}`, 'No bookings found for this passenger.');
}

$('routeBtn').addEventListener('click', doRouteReport);
$('dateBtn').addEventListener('click', doDateReport);
$('passengerBtn').addEventListener('click', doPassengerReport);

// Press Enter inside a report box to search (skipped when Enter just picked a city)
[['rSource', doRouteReport], ['rDest', doRouteReport],
 ['rDate', doDateReport], ['rPassenger', doPassengerReport]].forEach(([id, fn]) => {
  $(id).addEventListener('keydown', (e) => {
    if (e.key === 'Enter' && !e.defaultPrevented) { e.preventDefault(); fn(); }
  });
});

$('showAllBtn').addEventListener('click', () => {
  ['rSource', 'rDest', 'rDate', 'rPassenger'].forEach((id) => { $(id).value = ''; });
  loadAll();
});

// ---------- init ----------
$('travelDate').min = todayStr();
(async function initialize() {
  try {
    await loadBuses();
  } catch (error) {
    showAlert(error.message, 'danger');
  }
  await loadAll();
})();