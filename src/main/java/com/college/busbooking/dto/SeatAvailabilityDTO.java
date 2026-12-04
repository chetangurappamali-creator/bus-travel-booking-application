package com.college.busbooking.dto;

import java.util.List;

public class SeatAvailabilityDTO {

    private List<Integer> occupiedSeats;
    private List<Integer> restrictedSeats;

    public SeatAvailabilityDTO() { }

    public SeatAvailabilityDTO(List<Integer> occupiedSeats, List<Integer> restrictedSeats) {
        this.occupiedSeats = occupiedSeats;
        this.restrictedSeats = restrictedSeats;
    }

    public List<Integer> getOccupiedSeats() { return occupiedSeats; }
    public void setOccupiedSeats(List<Integer> occupiedSeats) { this.occupiedSeats = occupiedSeats; }
    public List<Integer> getRestrictedSeats() { return restrictedSeats; }
    public void setRestrictedSeats(List<Integer> restrictedSeats) { this.restrictedSeats = restrictedSeats; }
}
