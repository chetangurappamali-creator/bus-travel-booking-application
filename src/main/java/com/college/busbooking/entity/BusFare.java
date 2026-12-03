package com.college.busbooking.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;

@Entity
@Table(name = "BusFares")
public class BusFare {

    @Id
    @Column(name = "BusNumber", length = 20)
    private String busNumber;

    @Column(name = "FarePerSeat", nullable = false, precision = 10, scale = 2)
    private BigDecimal farePerSeat;

    public BusFare() { }

    public BusFare(String busNumber, BigDecimal farePerSeat) {
        this.busNumber = busNumber;
        this.farePerSeat = farePerSeat;
    }

    public String getBusNumber() { return busNumber; }
    public void setBusNumber(String busNumber) { this.busNumber = busNumber; }
    public BigDecimal getFarePerSeat() { return farePerSeat; }
    public void setFarePerSeat(BigDecimal farePerSeat) { this.farePerSeat = farePerSeat; }
}
