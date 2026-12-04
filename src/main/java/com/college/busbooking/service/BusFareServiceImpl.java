package com.college.busbooking.service;

import com.college.busbooking.dto.BusAvailabilityDTO;
import com.college.busbooking.dto.BusFareDTO;
import com.college.busbooking.entity.BusBooking;
import com.college.busbooking.entity.BusFare;
import com.college.busbooking.entity.PassengerGender;
import com.college.busbooking.exception.InvalidBookingException;
import com.college.busbooking.repository.BusRepository;
import com.college.busbooking.repository.BusFareRepository;
import com.college.busbooking.util.SeatLayout;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.Set;

@Service
public class BusFareServiceImpl implements BusFareService {

    private static final Pattern BUS_PATTERN = Pattern.compile("^[A-Za-z0-9][A-Za-z0-9 -]*$");
    private final BusFareRepository repository;
    private final BusRepository bookingRepository;

    public BusFareServiceImpl(BusFareRepository repository, BusRepository bookingRepository) {
        this.repository = repository;
        this.bookingRepository = bookingRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<BusFareDTO> getAllBusFares() {
        return repository.findAllByOrderByBusNumberAsc().stream()
                .map(bus -> new BusFareDTO(bus.getBusNumber(), bus.getFarePerSeat()))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<BusAvailabilityDTO> getAvailableBuses(LocalDate travelDate, Integer excludeBookingId,
                                                      PassengerGender passengerGender) {
        if (travelDate == null) throw new InvalidBookingException("Travel date is required");

        Map<String, Set<Integer>> bookedSeats = new HashMap<>();
        List<BusBooking> bookings = bookingRepository.findByTravelDate(travelDate).stream()
                .filter(booking -> excludeBookingId == null || !excludeBookingId.equals(booking.getBookingId()))
                .toList();
        for (BusBooking booking : bookings) {
            String busNumber = normalizeBusNumber(booking.getBusNumber());
            bookedSeats.computeIfAbsent(busNumber, key -> new HashSet<>()).add(booking.getSeatNumber());
        }

        Map<String, Set<Integer>> restrictedSeats = new HashMap<>();
        if (passengerGender != null) {
            for (BusBooking booking : bookings) {
                if (booking.getPassengerGender() == null || booking.getPassengerGender() == passengerGender) continue;
                String busNumber = normalizeBusNumber(booking.getBusNumber());
                for (Integer adjacentSeat : SeatLayout.adjacentSeats(booking.getSeatNumber())) {
                    if (!bookedSeats.getOrDefault(busNumber, Set.of()).contains(adjacentSeat)) {
                        restrictedSeats.computeIfAbsent(busNumber, key -> new HashSet<>()).add(adjacentSeat);
                    }
                }
            }
        }

        return repository.findAllByOrderByBusNumberAsc().stream()
                .map(bus -> {
                    String busNumber = normalizeBusNumber(bus.getBusNumber());
                    int available = 50 - bookedSeats.getOrDefault(busNumber, Set.of()).size()
                            - restrictedSeats.getOrDefault(busNumber, Set.of()).size();
                    return new BusAvailabilityDTO(bus.getBusNumber(), bus.getFarePerSeat(), available);
                })
                .filter(bus -> bus.getAvailableSeats() > 0)
                .toList();
    }

    @Override
    @Transactional
    public BusFareDTO saveBusFare(BusFareDTO dto) {
        if (dto == null || dto.getBusNumber() == null || dto.getBusNumber().trim().isEmpty()) {
            throw new InvalidBookingException("Bus number is required");
        }
        String busNumber = normalizeBusNumber(dto.getBusNumber());
        if (busNumber.length() > 20 || busNumber.length() < 4 || !BUS_PATTERN.matcher(busNumber).matches()) {
            throw new InvalidBookingException("Enter a valid bus number, e.g. KA19-F1234");
        }
        BigDecimal fare = dto.getFarePerSeat();
        if (fare == null || fare.compareTo(BigDecimal.ZERO) <= 0) {
            throw new InvalidBookingException("Fare per seat must be greater than zero");
        }
        fare = fare.setScale(2, RoundingMode.HALF_UP);

        BusFare bus = repository.findById(busNumber).orElse(null);
        if (bus == null) bus = new BusFare(busNumber, fare);
        bus.setFarePerSeat(fare);
        BusFare saved = repository.save(bus);
        return new BusFareDTO(saved.getBusNumber(), saved.getFarePerSeat());
    }

    private String normalizeBusNumber(String busNumber) {
        return busNumber.trim().replaceAll("\\s+", " ").toUpperCase(java.util.Locale.ROOT);
    }
}
