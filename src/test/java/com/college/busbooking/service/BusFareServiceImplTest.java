package com.college.busbooking.service;

import com.college.busbooking.dto.BusAvailabilityDTO;
import com.college.busbooking.entity.BusBooking;
import com.college.busbooking.entity.BusFare;
import com.college.busbooking.entity.PassengerGender;
import com.college.busbooking.exception.InvalidBookingException;
import com.college.busbooking.repository.BusFareRepository;
import com.college.busbooking.repository.BusRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BusFareServiceImplTest {

    @Mock
    private BusFareRepository fareRepository;

    @Mock
    private BusRepository bookingRepository;

    private BusFareServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new BusFareServiceImpl(fareRepository, bookingRepository);
    }

    @Test
    void getAvailableBuses_filtersFullBusesAndExcludesCurrentBooking() {
        LocalDate date = LocalDate.of(2026, 12, 15);
        when(fareRepository.findAllByOrderByBusNumberAsc()).thenReturn(List.of(
                new BusFare("BUS-A", new BigDecimal("800.00")),
                new BusFare("BUS-B", new BigDecimal("900.00")),
                new BusFare("BUS-C", new BigDecimal("1000.00"))));

        List<BusBooking> bookings = new ArrayList<>();
        bookings.add(booking(1, "BUS-A", 5, date));
        bookings.add(booking(9, "BUS-B", 2, date));
        for (int seat = 1; seat <= 50; seat++) {
            bookings.add(booking(100 + seat, "BUS-C", seat, date));
        }
        when(bookingRepository.findByTravelDate(date)).thenReturn(bookings);

        List<BusAvailabilityDTO> result = service.getAvailableBuses(date, 9, null);

        assertEquals(2, result.size());
        assertEquals("BUS-A", result.get(0).getBusNumber());
        assertEquals(49, result.get(0).getAvailableSeats());
        assertEquals(new BigDecimal("800.00"), result.get(0).getFarePerSeat());
        assertEquals("BUS-B", result.get(1).getBusNumber());
        assertEquals(50, result.get(1).getAvailableSeats());
    }

    @Test
    void getAvailableBuses_requiresTravelDate() {
        assertThrows(InvalidBookingException.class, () -> service.getAvailableBuses(null, null, null));
    }

    @Test
    void getAvailableBuses_excludesSeatsReservedForTheOppositeGender() {
        LocalDate date = LocalDate.of(2026, 12, 15);
        when(fareRepository.findAllByOrderByBusNumberAsc())
                .thenReturn(List.of(new BusFare("BUS-A", new BigDecimal("800.00"))));
        BusBooking femalePassenger = booking(1, "BUS-A", 1, date);
        femalePassenger.setPassengerGender(PassengerGender.FEMALE);
        when(bookingRepository.findByTravelDate(date)).thenReturn(List.of(femalePassenger));

        List<BusAvailabilityDTO> result = service.getAvailableBuses(date, null, PassengerGender.MALE);

        assertEquals(48, result.get(0).getAvailableSeats());
    }

    private BusBooking booking(int id, String busNumber, int seat, LocalDate date) {
        BusBooking booking = new BusBooking();
        booking.setBookingId(id);
        booking.setBusNumber(busNumber);
        booking.setSeatNumber(seat);
        booking.setTravelDate(date);
        return booking;
    }
}
