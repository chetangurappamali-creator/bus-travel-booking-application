package com.college.busbooking.repository;

import com.college.busbooking.entity.BusFare;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface BusFareRepository extends JpaRepository<BusFare, String> {
    List<BusFare> findAllByOrderByBusNumberAsc();
}
