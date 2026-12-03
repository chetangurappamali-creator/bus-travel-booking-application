package com.college.busbooking.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public class BusFareDTO {

    @NotBlank(message = "Bus number is required")
    @Size(max = 20, message = "Bus number must be at most 20 characters")
    @Pattern(regexp = "^\\s*[A-Za-z0-9][A-Za-z0-9 -]*$",
            message = "Bus number may contain only letters, digits, spaces and hyphens")
    private String busNumber;

    @NotNull(message = "Fare per seat is required")
    @DecimalMin(value = "0.00", inclusive = false, message = "Fare per seat must be greater than zero")
    @Digits(integer = 8, fraction = 2, message = "Fare per seat allows up to 8 digits and 2 decimals")
    private BigDecimal farePerSeat;

    public BusFareDTO() { }

    public BusFareDTO(String busNumber, BigDecimal farePerSeat) {
        this.busNumber = busNumber;
        this.farePerSeat = farePerSeat;
    }

    public String getBusNumber() { return busNumber; }
    public void setBusNumber(String busNumber) { this.busNumber = busNumber; }
    public BigDecimal getFarePerSeat() { return farePerSeat; }
    public void setFarePerSeat(BigDecimal farePerSeat) { this.farePerSeat = farePerSeat; }
}
