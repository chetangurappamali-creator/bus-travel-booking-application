package com.college.busbooking.dto;

import java.math.BigDecimal;

public class BusAvailabilityDTO {

    private String busNumber;
    private BigDecimal farePerSeat;
    private int availableSeats;

    public BusAvailabilityDTO() { }

    public BusAvailabilityDTO(String busNumber, BigDecimal farePerSeat, int availableSeats) {
        this.busNumber = busNumber;
        this.farePerSeat = farePerSeat;
        this.availableSeats = availableSeats;
    }

    public String getBusNumber() { return busNumber; }
    public void setBusNumber(String busNumber) { this.busNumber = busNumber; }
    public BigDecimal getFarePerSeat() { return farePerSeat; }
    public void setFarePerSeat(BigDecimal farePerSeat) { this.farePerSeat = farePerSeat; }
    public int getAvailableSeats() { return availableSeats; }
    public void setAvailableSeats(int availableSeats) { this.availableSeats = availableSeats; }
}
