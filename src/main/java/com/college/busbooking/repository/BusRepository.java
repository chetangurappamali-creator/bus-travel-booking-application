package com.college.busbooking.repository;

import com.college.busbooking.entity.BusBooking;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

/** Layer 3: Persistence layer (Spring Data JPA). */
public interface BusRepository extends JpaRepository<BusBooking, Integer> {

    // ---- Required by the specification ----
    List<BusBooking> findBySourceIgnoreCaseAndDestinationIgnoreCase(String source, String destination);

    List<BusBooking> findByTravelDate(LocalDate travelDate);

    List<BusBooking> findByBusNumberIgnoreCaseAndTravelDate(String busNumber, LocalDate travelDate);

    List<BusBooking> findByPassengerNameIgnoreCase(String passengerName);

    // ---- Extra: partial-name fallback for the passenger report ----
    List<BusBooking> findByPassengerNameContainingIgnoreCase(String namePart);

    /** Duplicate-seat check for NEW bookings. */
    boolean existsByBusNumberIgnoreCaseAndTravelDateAndSeatNumber(
            String busNumber, LocalDate travelDate, Integer seatNumber);

    /** Duplicate-seat check for UPDATES: excludes the booking being edited. */
    boolean existsByBusNumberIgnoreCaseAndTravelDateAndSeatNumberAndBookingIdNot(
            String busNumber, LocalDate travelDate, Integer seatNumber, Integer bookingId);
}