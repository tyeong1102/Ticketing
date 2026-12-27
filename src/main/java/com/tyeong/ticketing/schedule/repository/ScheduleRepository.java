package com.tyeong.ticketing.schedule.repository;

import com.tyeong.ticketing.schedule.domain.Schedule;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ScheduleRepository extends JpaRepository<Schedule, Long> {

	List<Schedule> findByPerformanceIdOrderByStartsAt(Long performanceId);

}
