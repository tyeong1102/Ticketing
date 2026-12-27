package com.tyeong.ticketing.hold.repository;

import com.tyeong.ticketing.hold.domain.SeatHoldHistory;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SeatHoldHistoryRepository extends JpaRepository<SeatHoldHistory, Long> {
}
