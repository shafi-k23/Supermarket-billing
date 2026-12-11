package com.supermarket.repository;

import com.supermarket.model.Counter;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CounterRepository extends JpaRepository<Counter, Long> {

    List<Counter> findAllByOrderByIdAsc();

    List<Counter> findByIsActiveTrueOrderByIdAsc();

    boolean existsByCodeIgnoreCase(String code);
}
