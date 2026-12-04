package com.college.busbooking.controller;

import com.college.busbooking.dto.BusAvailabilityDTO;
import com.college.busbooking.dto.BusFareDTO;
import com.college.busbooking.entity.PassengerGender;
import com.college.busbooking.service.BusFareService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/v1/buses")
public class BusFareController {

    private final BusFareService service;

    public BusFareController(BusFareService service) {
        this.service = service;
    }

    @GetMapping
    public ResponseEntity<List<BusFareDTO>> getAll() {
        return ResponseEntity.ok(service.getAllBusFares());
    }

    @GetMapping("/available")
    public ResponseEntity<List<BusAvailabilityDTO>> getAvailable(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate travelDate,
            @RequestParam(required = false) Integer excludeBookingId,
            @RequestParam(required = false) PassengerGender passengerGender) {
        return ResponseEntity.ok(service.getAvailableBuses(travelDate, excludeBookingId, passengerGender));
    }

    @PutMapping
    public ResponseEntity<BusFareDTO> save(@Valid @RequestBody BusFareDTO dto) {
        return ResponseEntity.ok(service.saveBusFare(dto));
    }
}
