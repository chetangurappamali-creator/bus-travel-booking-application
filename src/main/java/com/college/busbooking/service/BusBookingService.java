package com.college.busbooking.service;

import com.college.busbooking.dto.BusBookingDTO;
import com.college.busbooking.dto.SeatAvailabilityDTO;
import com.college.busbooking.entity.PassengerGender;

import java.time.LocalDate;
import java.util.List;

/** Layer 2: business logic contract. */
public interface BusBookingService {
    BusBookingDTO addBooking(BusBookingDTO dto);
    List<BusBookingDTO> getAllBookings();
    BusBookingDTO getBookingById(Integer id);
    BusBookingDTO updateBooking(Integer id, BusBookingDTO dto);
    void cancelBooking(Integer id);
    List<BusBookingDTO> searchByRoute(String source, String destination);
    List<BusBookingDTO> searchByTravelDate(LocalDate travelDate);
    List<BusBookingDTO> searchByPassengerName(String passengerName);
    List<Integer> getOccupiedSeats(String busNumber, LocalDate travelDate, Integer excludeBookingId);
    SeatAvailabilityDTO getSeatAvailability(String busNumber, LocalDate travelDate,
                                            PassengerGender passengerGender, Integer excludeBookingId);
}
