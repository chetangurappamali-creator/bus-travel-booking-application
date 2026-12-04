package com.college.busbooking.dto;

import com.college.busbooking.entity.PassengerGender;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;

/** Data Transfer Object used for all API requests and responses. */
public class BusBookingDTO {

    private Integer bookingId;

    @NotBlank(message = "Passenger name is required")
    @Size(max = 100, message = "Passenger name must be at most 100 characters")
    @Pattern(regexp = "^\\s*\\p{L}[\\p{L} .'-]*$",
             message = "Passenger name must contain only letters (no numbers)")
    private String passengerName;

    private PassengerGender passengerGender;

    @NotBlank(message = "Bus number is required")
    @Size(max = 20, message = "Bus number must be at most 20 characters")
    @Pattern(regexp = "^\\s*[A-Za-z0-9][A-Za-z0-9 -]*$",
             message = "Bus number may contain only letters, digits, spaces and hyphens")
    private String busNumber;

    @NotBlank(message = "Source is required")
    @Size(max = 50, message = "Source must be at most 50 characters")
    @Pattern(regexp = "^\\s*\\p{L}[\\p{L} .-]*$",
             message = "Source must contain only letters (no numbers)")
    private String source;

    @NotBlank(message = "Destination is required")
    @Size(max = 50, message = "Destination must be at most 50 characters")
    @Pattern(regexp = "^\\s*\\p{L}[\\p{L} .-]*$",
             message = "Destination must contain only letters (no numbers)")
    private String destination;

    // The "today or future" rule is checked in BusBookingServiceImpl
    // (so an old booking can still be edited without changing its date).
    @NotNull(message = "Travel date is required (format yyyy-MM-dd)")
    private LocalDate travelDate;

    @NotNull(message = "Seat number is required")
    @Min(value = 1, message = "Seat number must be between 1 and 50")
    @Max(value = 50, message = "Seat number must be between 1 and 50")
    private Integer seatNumber;

    private BigDecimal ticketFare;

    public BusBookingDTO() { }

    public Integer getBookingId() { return bookingId; }
    public void setBookingId(Integer bookingId) { this.bookingId = bookingId; }
    public String getPassengerName() { return passengerName; }
    public void setPassengerName(String passengerName) { this.passengerName = passengerName; }
    public PassengerGender getPassengerGender() { return passengerGender; }
    public void setPassengerGender(PassengerGender passengerGender) { this.passengerGender = passengerGender; }
    public String getBusNumber() { return busNumber; }
    public void setBusNumber(String busNumber) { this.busNumber = busNumber; }
    public String getSource() { return source; }
    public void setSource(String source) { this.source = source; }
    public String getDestination() { return destination; }
    public void setDestination(String destination) { this.destination = destination; }
    public LocalDate getTravelDate() { return travelDate; }
    public void setTravelDate(LocalDate travelDate) { this.travelDate = travelDate; }
    public Integer getSeatNumber() { return seatNumber; }
    public void setSeatNumber(Integer seatNumber) { this.seatNumber = seatNumber; }
    public BigDecimal getTicketFare() { return ticketFare; }
    public void setTicketFare(BigDecimal ticketFare) { this.ticketFare = ticketFare; }
}