package com.college.busbooking.service;

import com.college.busbooking.dto.BusBookingDTO;
import com.college.busbooking.entity.BusBooking;
import com.college.busbooking.entity.BusFare;
import com.college.busbooking.entity.PassengerGender;
import com.college.busbooking.exception.BookingNotFoundException;
import com.college.busbooking.exception.DuplicateSeatException;
import com.college.busbooking.exception.InvalidBookingException;
import com.college.busbooking.mapper.BusBookingMapper;
import com.college.busbooking.repository.BusFareRepository;
import com.college.busbooking.repository.BusRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BusBookingServiceImplTest {

    @Mock
    private BusRepository repository;

    @Mock
    private BusFareRepository fareRepository;

    private BusBookingServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new BusBookingServiceImpl(repository, fareRepository, new BusBookingMapper());
        lenient().when(fareRepository.findById("KA19-F1234"))
                .thenReturn(Optional.of(new BusFare("KA19-F1234", new BigDecimal("850.00"))));
    }

    private BusBookingDTO validDto() {
        BusBookingDTO d = new BusBookingDTO();
        d.setPassengerName("  Chetan  ");
        d.setPassengerGender(PassengerGender.MALE);
        d.setBusNumber("ka19-f1234");
        d.setSource("Mangalore");
        d.setDestination("Bangalore");
        d.setTravelDate(LocalDate.now().plusDays(5));
        d.setSeatNumber(12);
        d.setTicketFare(new BigDecimal("850"));
        return d;
    }

    private BusBooking entity(int id) {
        BusBooking b = new BusBooking();
        b.setBookingId(id);
        b.setPassengerName("Chetan");
        b.setPassengerGender(PassengerGender.MALE);
        b.setBusNumber("KA19-F1234");
        b.setSource("Mangalore");
        b.setDestination("Bangalore");
        b.setTravelDate(LocalDate.now().plusDays(5));
        b.setSeatNumber(12);
        b.setTicketFare(new BigDecimal("850.00"));
        return b;
    }

    @Test
    void addBooking_success_trimsInput() {
        BusBookingDTO request = validDto();
        request.setTicketFare(new BigDecimal("1.00"));
        when(repository.saveAndFlush(any(BusBooking.class))).thenAnswer(i -> {
            BusBooking b = i.getArgument(0);
            b.setBookingId(1);
            return b;
        });
        BusBookingDTO result = service.addBooking(request);
        assertEquals(1, result.getBookingId());
        assertEquals("Chetan", result.getPassengerName());
        assertEquals(PassengerGender.MALE, result.getPassengerGender());
        assertEquals("KA19-F1234", result.getBusNumber());
        assertEquals(new BigDecimal("850.00"), result.getTicketFare());
    }

    @Test
    void addBooking_requiresPassengerGender() {
        BusBookingDTO dto = validDto();
        dto.setPassengerGender(null);

        assertThrows(InvalidBookingException.class, () -> service.addBooking(dto));
        verify(repository, never()).saveAndFlush(any());
    }

    @Test
    void addBooking_unconfiguredBus_rejected() {
        BusBookingDTO dto = validDto();
        dto.setBusNumber("KA20-B5678");
        assertThrows(InvalidBookingException.class, () -> service.addBooking(dto));
        verify(repository, never()).saveAndFlush(any());
    }

    @Test
    void addBooking_sameSourceAndDestination_rejected() {
        BusBookingDTO d = validDto();
        d.setDestination(" MANGALORE ");
        assertThrows(InvalidBookingException.class, () -> service.addBooking(d));
        verify(repository, never()).saveAndFlush(any());
    }

    @Test
    void addBooking_invalidSeat_rejected() {
        BusBookingDTO low = validDto();
        low.setSeatNumber(0);
        BusBookingDTO high = validDto();
        high.setSeatNumber(51);
        assertThrows(InvalidBookingException.class, () -> service.addBooking(low));
        assertThrows(InvalidBookingException.class, () -> service.addBooking(high));
    }

    @Test
    void addBooking_pastDate_rejected() {
        BusBookingDTO d = validDto();
        d.setTravelDate(LocalDate.now().minusDays(1));
        assertThrows(InvalidBookingException.class, () -> service.addBooking(d));
    }

    @Test
    void addBooking_usesConfiguredFareEvenWhenRequestFareDiffers() {
        BusBookingDTO d = validDto();
        d.setTicketFare(BigDecimal.ZERO);
        when(repository.saveAndFlush(any(BusBooking.class))).thenAnswer(i -> i.getArgument(0));
        assertEquals(new BigDecimal("850.00"), service.addBooking(d).getTicketFare());
    }

    @Test
    void addBooking_duplicateSeat_rejected() {
        when(repository.existsByBusNumberIgnoreCaseAndTravelDateAndSeatNumber(anyString(), any(LocalDate.class), anyInt()))
                .thenReturn(true);
        assertThrows(DuplicateSeatException.class, () -> service.addBooking(validDto()));
        verify(repository, never()).saveAndFlush(any());
    }

    @Test
    void addBooking_rejectsOppositeGenderInAdjacentSeat() {
        BusBookingDTO dto = validDto();
        dto.setSeatNumber(13);
        BusBooking adjacent = entity(2);
        adjacent.setSeatNumber(14);
        adjacent.setPassengerGender(PassengerGender.FEMALE);
        when(repository.findByBusNumberIgnoreCaseAndTravelDate("KA19-F1234", dto.getTravelDate()))
                .thenReturn(List.of(adjacent));

        assertThrows(InvalidBookingException.class, () -> service.addBooking(dto));
        verify(repository, never()).saveAndFlush(any());
    }

    @Test
    void addBooking_allowsSameGenderInAdjacentSeat() {
        BusBookingDTO dto = validDto();
        dto.setSeatNumber(13);
        BusBooking adjacent = entity(2);
        adjacent.setSeatNumber(14);
        when(repository.findByBusNumberIgnoreCaseAndTravelDate("KA19-F1234", dto.getTravelDate()))
                .thenReturn(List.of(adjacent));
        when(repository.saveAndFlush(any(BusBooking.class))).thenAnswer(i -> i.getArgument(0));

        assertEquals(PassengerGender.MALE, service.addBooking(dto).getPassengerGender());
    }

    @Test
    void addBooking_allowsOppositeGenderAcrossTheAisle() {
        BusBookingDTO dto = validDto();
        dto.setSeatNumber(3);
        BusBooking acrossAisle = entity(2);
        acrossAisle.setSeatNumber(2);
        acrossAisle.setPassengerGender(PassengerGender.FEMALE);
        when(repository.findByBusNumberIgnoreCaseAndTravelDate("KA19-F1234", dto.getTravelDate()))
                .thenReturn(List.of(acrossAisle));
        when(repository.saveAndFlush(any(BusBooking.class))).thenAnswer(i -> i.getArgument(0));

        assertEquals(3, service.addBooking(dto).getSeatNumber());
    }

    @Test
    void updateBooking_keepingOwnSeat_isAllowed() {
        when(repository.findById(7)).thenReturn(Optional.of(entity(7)));
        when(repository.existsByBusNumberIgnoreCaseAndTravelDateAndSeatNumberAndBookingIdNot(
                anyString(), any(LocalDate.class), anyInt(), eq(7))).thenReturn(false);
        when(repository.saveAndFlush(any(BusBooking.class))).thenAnswer(i -> i.getArgument(0));
        BusBookingDTO result = service.updateBooking(7, validDto());
        assertEquals(12, result.getSeatNumber());
    }

    @Test
    void updateBooking_seatTakenByAnother_rejected() {
        when(repository.findById(7)).thenReturn(Optional.of(entity(7)));
        when(repository.existsByBusNumberIgnoreCaseAndTravelDateAndSeatNumberAndBookingIdNot(
                anyString(), any(LocalDate.class), anyInt(), eq(7))).thenReturn(true);
        assertThrows(DuplicateSeatException.class, () -> service.updateBooking(7, validDto()));
    }

    @Test
    void updateBooking_rejectsGenderMismatchWithAdjacentPassenger() {
        BusBooking existing = entity(7);
        BusBooking adjacent = entity(8);
        adjacent.setSeatNumber(11);
        when(repository.findById(7)).thenReturn(Optional.of(existing));
        when(repository.existsByBusNumberIgnoreCaseAndTravelDateAndSeatNumberAndBookingIdNot(
                anyString(), any(LocalDate.class), anyInt(), eq(7))).thenReturn(false);
        when(repository.findByBusNumberIgnoreCaseAndTravelDate("KA19-F1234", existing.getTravelDate()))
                .thenReturn(List.of(existing, adjacent));
        BusBookingDTO request = validDto();
        request.setPassengerGender(PassengerGender.FEMALE);

        assertThrows(InvalidBookingException.class, () -> service.updateBooking(7, request));
    }

    @Test
    void getUpdateDelete_unknownId_throwsNotFound() {
        when(repository.findById(99)).thenReturn(Optional.empty());
        assertThrows(BookingNotFoundException.class, () -> service.getBookingById(99));
        assertThrows(BookingNotFoundException.class, () -> service.updateBooking(99, validDto()));
        assertThrows(BookingNotFoundException.class, () -> service.cancelBooking(99));
    }

    @Test
    void cancelBooking_success() {
        BusBooking b = entity(3);
        when(repository.findById(3)).thenReturn(Optional.of(b));
        service.cancelBooking(3);
        verify(repository).delete(b);
    }

    @Test
    void routeReport_success() {
        when(repository.findBySourceIgnoreCaseAndDestinationIgnoreCase("Mangalore", "Bangalore"))
                .thenReturn(List.of(entity(1)));
        assertEquals(1, service.searchByRoute(" Mangalore ", "Bangalore").size());
    }

    @Test
    void dateReport_success() {
        LocalDate date = LocalDate.now().plusDays(5);
        when(repository.findByTravelDate(date)).thenReturn(List.of(entity(1), entity(2)));
        assertEquals(2, service.searchByTravelDate(date).size());
    }

    @Test
    void getOccupiedSeats_excludesBookingBeingEdited() {
        BusBooking first = entity(7);
        BusBooking second = entity(8);
        second.setSeatNumber(13);
        when(repository.findByBusNumberIgnoreCaseAndTravelDate("KA19-F1234", first.getTravelDate()))
                .thenReturn(List.of(first, second));

        assertEquals(List.of(13), service.getOccupiedSeats("ka19-f1234", first.getTravelDate(), 7));
    }

    @Test
    void getSeatAvailability_marksAdjacentSeatsReservedForTheOppositeGender() {
        BusBooking femalePassenger = entity(8);
        femalePassenger.setPassengerGender(PassengerGender.FEMALE);
        when(repository.findByBusNumberIgnoreCaseAndTravelDate("KA19-F1234", femalePassenger.getTravelDate()))
                .thenReturn(List.of(femalePassenger));

        var result = service.getSeatAvailability(
                "ka19-f1234", femalePassenger.getTravelDate(), PassengerGender.MALE, null);

        assertEquals(List.of(12), result.getOccupiedSeats());
        assertEquals(List.of(11), result.getRestrictedSeats());
    }

    @Test
    void passengerReport_success() {
        when(repository.findByPassengerNameIgnoreCase("Chetan")).thenReturn(List.of(entity(1)));
        assertEquals("Chetan", service.searchByPassengerName("Chetan").get(0).getPassengerName());
    }
}
