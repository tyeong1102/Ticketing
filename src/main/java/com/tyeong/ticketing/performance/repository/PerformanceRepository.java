package com.tyeong.ticketing.performance.repository;

import com.tyeong.ticketing.performance.domain.Performance;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PerformanceRepository extends JpaRepository<Performance, Long> {
}
