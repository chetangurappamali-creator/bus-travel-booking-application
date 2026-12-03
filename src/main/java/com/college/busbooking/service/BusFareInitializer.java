package com.college.busbooking.service;

import com.college.busbooking.entity.BusBooking;
import com.college.busbooking.entity.BusFare;
import com.college.busbooking.repository.BusFareRepository;
import com.college.busbooking.repository.BusRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

@Component
public class BusFareInitializer implements ApplicationRunner {

    private final BusRepository bookingRepository;
    private final BusFareRepository fareRepository;

    public BusFareInitializer(BusRepository bookingRepository, BusFareRepository fareRepository) {
        this.bookingRepository = bookingRepository;
        this.fareRepository = fareRepository;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        Set<String> registered = new HashSet<>();
        fareRepository.findAll().forEach(bus -> registered.add(bus.getBusNumber()));
        for (BusBooking booking : bookingRepository.findAll()) {
            String busNumber = booking.getBusNumber().trim().replaceAll("\\s+", " ").toUpperCase(Locale.ROOT);
            if (registered.add(busNumber)) {
                fareRepository.save(new BusFare(busNumber, booking.getTicketFare()));
            }
        }
    }
}
