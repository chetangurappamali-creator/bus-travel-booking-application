package com.college.busbooking.service;

import com.college.busbooking.dto.BusFareDTO;
import com.college.busbooking.dto.BusAvailabilityDTO;
import com.college.busbooking.entity.PassengerGender;

import java.time.LocalDate;
import java.util.List;

public interface BusFareService {
    List<BusFareDTO> getAllBusFares();
    List<BusAvailabilityDTO> getAvailableBuses(LocalDate travelDate, Integer excludeBookingId,
                                              PassengerGender passengerGender);
    BusFareDTO saveBusFare(BusFareDTO dto);
}
