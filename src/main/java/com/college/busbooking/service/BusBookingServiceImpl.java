package com.college.busbooking.service;

import com.college.busbooking.dto.BusBookingDTO;
import com.college.busbooking.dto.SeatAvailabilityDTO;
import com.college.busbooking.entity.BusBooking;
import com.college.busbooking.entity.PassengerGender;
import com.college.busbooking.exception.BookingNotFoundException;
import com.college.busbooking.exception.DuplicateSeatException;
import com.college.busbooking.exception.InvalidBookingException;
import com.college.busbooking.mapper.BusBookingMapper;
import com.college.busbooking.repository.BusFareRepository;
import com.college.busbooking.repository.BusRepository;
import com.college.busbooking.util.SeatLayout;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Pattern;

@Service
public class BusBookingServiceImpl implements BusBookingService {

    private static final int MIN_SEAT = 1;
    private static final int MAX_SEAT = 50;

    // Letters (any language), spaces, dots, apostrophes, hyphens - NO digits
    private static final Pattern NAME_PATTERN = Pattern.compile("^\\p{L}[\\p{L} .'-]*$");
    private static final Pattern CITY_PATTERN = Pattern.compile("^\\p{L}[\\p{L} .-]*$");
    private static final Pattern BUS_PATTERN = Pattern.compile("^[A-Za-z0-9][A-Za-z0-9 -]*$");

    private final BusRepository repository;
    private final BusFareRepository fareRepository;
    private final BusBookingMapper mapper;

    public BusBookingServiceImpl(BusRepository repository, BusFareRepository fareRepository, BusBookingMapper mapper) {
        this.repository = repository;
        this.fareRepository = fareRepository;
        this.mapper = mapper;
    }

    @Override
    @Transactional
    public BusBookingDTO addBooking(BusBookingDTO dto) {
        BusBooking booking = validateAndNormalize(dto, null);
        booking.setBookingId(null);
        if (repository.existsByBusNumberIgnoreCaseAndTravelDateAndSeatNumber(
                booking.getBusNumber(), booking.getTravelDate(), booking.getSeatNumber())) {
            throw duplicate(booking);
        }
        validateSeatGender(booking, null);
        return saveSafely(booking);
    }

    @Override
    @Transactional(readOnly = true)
    public List<BusBookingDTO> getAllBookings() {
        return mapper.toDtoList(repository.findAll());
    }

    @Override
    @Transactional(readOnly = true)
    public BusBookingDTO getBookingById(Integer id) {
        return mapper.toDto(findOrThrow(id));
    }

    @Override
    @Transactional
    public BusBookingDTO updateBooking(Integer id, BusBookingDTO dto) {
        BusBooking existing = findOrThrow(id);
        if (dto != null && dto.getPassengerGender() == null) {
            dto.setPassengerGender(existing.getPassengerGender());
        }
        // Pass the saved date so an old booking can be edited without changing its date.
        BusBooking updated = validateAndNormalize(dto, existing.getTravelDate());
        // The booking being edited is excluded, so keeping its own seat is allowed.
        if (repository.existsByBusNumberIgnoreCaseAndTravelDateAndSeatNumberAndBookingIdNot(
                updated.getBusNumber(), updated.getTravelDate(), updated.getSeatNumber(), id)) {
            throw duplicate(updated);
        }
        validateSeatGender(updated, id);
        existing.setPassengerName(updated.getPassengerName());
        existing.setPassengerGender(updated.getPassengerGender());
        existing.setBusNumber(updated.getBusNumber());
        existing.setSource(updated.getSource());
        existing.setDestination(updated.getDestination());
        existing.setTravelDate(updated.getTravelDate());
        existing.setSeatNumber(updated.getSeatNumber());
        existing.setTicketFare(updated.getTicketFare());
        return saveSafely(existing);
    }

    @Override
    @Transactional
    public void cancelBooking(Integer id) {
        repository.delete(findOrThrow(id));
    }

    @Override
    @Transactional(readOnly = true)
    public List<BusBookingDTO> searchByRoute(String source, String destination) {
        if (isBlank(source) || isBlank(destination)) {
            throw new InvalidBookingException("Both source and destination are required for route search");
        }
        return mapper.toDtoList(
                repository.findBySourceIgnoreCaseAndDestinationIgnoreCase(clean(source), clean(destination)));
    }

    @Override
    @Transactional(readOnly = true)
    public List<BusBookingDTO> searchByTravelDate(LocalDate travelDate) {
        if (travelDate == null) {
            throw new InvalidBookingException("Travel date is required");
        }
        return mapper.toDtoList(repository.findByTravelDate(travelDate));
    }

    @Override
    @Transactional(readOnly = true)
    public List<BusBookingDTO> searchByPassengerName(String passengerName) {
        if (isBlank(passengerName)) {
            throw new InvalidBookingException("Passenger name is required for search");
        }
        String name = clean(passengerName);
        // 1) exact (case-insensitive) match - required by the specification
        List<BusBooking> result = repository.findByPassengerNameIgnoreCase(name);
        // 2) nothing found: fall back to partial match so "Chetan" finds "Chetan Shetty"
        if (result.isEmpty()) {
            result = repository.findByPassengerNameContainingIgnoreCase(name);
        }
        return mapper.toDtoList(result);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Integer> getOccupiedSeats(String busNumber, LocalDate travelDate, Integer excludeBookingId) {
        if (isBlank(busNumber)) throw new InvalidBookingException("Bus number is required");
        if (travelDate == null) throw new InvalidBookingException("Travel date is required");
        String normalizedBus = clean(busNumber).toUpperCase(Locale.ROOT);
        return repository.findByBusNumberIgnoreCaseAndTravelDate(normalizedBus, travelDate).stream()
                .filter(booking -> excludeBookingId == null || !excludeBookingId.equals(booking.getBookingId()))
                .map(BusBooking::getSeatNumber)
                .sorted()
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public SeatAvailabilityDTO getSeatAvailability(String busNumber, LocalDate travelDate,
                                                   PassengerGender passengerGender, Integer excludeBookingId) {
        if (isBlank(busNumber)) throw new InvalidBookingException("Bus number is required");
        if (travelDate == null) throw new InvalidBookingException("Travel date is required");
        if (passengerGender == null) throw new InvalidBookingException("Passenger gender is required");

        String normalizedBus = clean(busNumber).toUpperCase(Locale.ROOT);
        List<BusBooking> bookings = repository.findByBusNumberIgnoreCaseAndTravelDate(normalizedBus, travelDate)
                .stream()
                .filter(booking -> excludeBookingId == null || !excludeBookingId.equals(booking.getBookingId()))
                .toList();
        Set<Integer> occupiedSeats = new TreeSet<>();
        bookings.forEach(booking -> occupiedSeats.add(booking.getSeatNumber()));

        Set<Integer> restrictedSeats = new TreeSet<>();
        for (BusBooking booking : bookings) {
            if (booking.getPassengerGender() != null && booking.getPassengerGender() != passengerGender) {
                for (Integer adjacentSeat : SeatLayout.adjacentSeats(booking.getSeatNumber())) {
                    if (!occupiedSeats.contains(adjacentSeat)) restrictedSeats.add(adjacentSeat);
                }
            }
        }
        return new SeatAvailabilityDTO(List.copyOf(occupiedSeats), List.copyOf(restrictedSeats));
    }

    // ---------------- helpers ----------------

    private BusBooking findOrThrow(Integer id) {
        if (id == null) throw new InvalidBookingException("Booking ID is required");
        return repository.findById(id).orElseThrow(() -> new BookingNotFoundException(id));
    }

    private BusBookingDTO saveSafely(BusBooking booking) {
        try {
            // saveAndFlush forces the INSERT/UPDATE now, so a concurrent duplicate is caught here.
            return mapper.toDto(repository.saveAndFlush(booking));
        } catch (DataIntegrityViolationException ex) {
            throw duplicate(booking);
        }
    }

    private DuplicateSeatException duplicate(BusBooking b) {
        return new DuplicateSeatException("Seat " + b.getSeatNumber() + " on bus " + b.getBusNumber()
                + " is already booked for " + b.getTravelDate());
    }

    private boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }

    /** Trims and collapses repeated spaces. */
    private String clean(String s) {
        return s.trim().replaceAll("\\s+", " ");
    }

    /**
     * Applies all business rules, trims text and returns a clean entity.
     *
     * @param originalDate the date already saved (null for a NEW booking). A past date is
     *                     rejected, except when editing a booking and the date is unchanged.
     */
    private BusBooking validateAndNormalize(BusBookingDTO dto, LocalDate originalDate) {
        if (dto == null) throw new InvalidBookingException("Booking data is required");
        if (isBlank(dto.getPassengerName())) throw new InvalidBookingException("Passenger name cannot be empty");
        if (dto.getPassengerGender() == null && originalDate == null) {
            throw new InvalidBookingException("Passenger gender is required");
        }
        if (isBlank(dto.getBusNumber())) throw new InvalidBookingException("Bus number cannot be empty");
        if (isBlank(dto.getSource())) throw new InvalidBookingException("Source cannot be empty");
        if (isBlank(dto.getDestination())) throw new InvalidBookingException("Destination cannot be empty");

        String name = clean(dto.getPassengerName());
        String busNumber = clean(dto.getBusNumber()).toUpperCase();
        String source = clean(dto.getSource());
        String destination = clean(dto.getDestination());

        if (name.length() < 2 || !NAME_PATTERN.matcher(name).matches()) {
            throw new InvalidBookingException(
                    "Passenger name must contain only letters, spaces, dots, apostrophes or hyphens (no numbers)");
        }
        if (busNumber.length() < 4 || !BUS_PATTERN.matcher(busNumber).matches()) {
            throw new InvalidBookingException(
                    "Bus number must be at least 4 characters and contain only letters, digits, spaces or hyphens");
        }
        if (!CITY_PATTERN.matcher(source).matches()) {
            throw new InvalidBookingException("Source must contain only letters (no numbers)");
        }
        if (!CITY_PATTERN.matcher(destination).matches()) {
            throw new InvalidBookingException("Destination must contain only letters (no numbers)");
        }
        if (source.equalsIgnoreCase(destination)) {
            throw new InvalidBookingException("Source and destination must not be the same");
        }
        if (dto.getSeatNumber() == null || dto.getSeatNumber() < MIN_SEAT || dto.getSeatNumber() > MAX_SEAT) {
            throw new InvalidBookingException("Seat number must be between " + MIN_SEAT + " and " + MAX_SEAT);
        }
        if (dto.getTravelDate() == null) throw new InvalidBookingException("Travel date is required");
        if (dto.getTravelDate().isBefore(LocalDate.now()) && !dto.getTravelDate().equals(originalDate)) {
            throw new InvalidBookingException("Travel date must be today or a future date");
        }
        BigDecimal busFare = fareRepository.findById(busNumber)
                .orElseThrow(() -> new InvalidBookingException(
                        "No fare is configured for bus " + busNumber + ". Add the bus and its fare first."))
                .getFarePerSeat();

        BusBooking b = new BusBooking();
        b.setPassengerName(name);
        b.setPassengerGender(dto.getPassengerGender());
        b.setBusNumber(busNumber);
        b.setSource(source);
        b.setDestination(destination);
        b.setTravelDate(dto.getTravelDate());
        b.setSeatNumber(dto.getSeatNumber());
        b.setTicketFare(busFare.setScale(2, RoundingMode.HALF_UP));
        return b;
    }

    private void validateSeatGender(BusBooking booking, Integer excludeBookingId) {
        if (booking.getPassengerGender() == null) return;
        for (BusBooking adjacentBooking : repository.findByBusNumberIgnoreCaseAndTravelDate(
                booking.getBusNumber(), booking.getTravelDate())) {
            if (excludeBookingId != null && excludeBookingId.equals(adjacentBooking.getBookingId())) continue;
            if (adjacentBooking.getPassengerGender() == null
                    || adjacentBooking.getPassengerGender() == booking.getPassengerGender()) continue;
            if (SeatLayout.adjacentSeats(adjacentBooking.getSeatNumber()).contains(booking.getSeatNumber())) {
                throw new InvalidBookingException("Seat " + booking.getSeatNumber()
                        + " must be next to a passenger of the same gender.");
            }
        }
    }
}