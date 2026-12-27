package com.tyeong.ticketing.schedule.service;

import com.tyeong.ticketing.performance.exception.PerformanceNotFoundException;
import com.tyeong.ticketing.performance.repository.PerformanceRepository;
import com.tyeong.ticketing.schedule.dto.ScheduleListResponse;
import com.tyeong.ticketing.schedule.dto.ScheduleSeatsResponse;
import com.tyeong.ticketing.schedule.exception.ScheduleNotFoundException;
import com.tyeong.ticketing.schedule.repository.ScheduleRepository;
import com.tyeong.ticketing.schedule.repository.ScheduleSeatRepository;
import java.time.Clock;
import java.time.LocalDateTime;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 목록이 비었을 때 "없는 자원"(404)과 "아직 비어 있음"(200)을 구분하려고 존재 여부를 먼저 확인한다. */
@Service
public class ScheduleService {

	private final PerformanceRepository performanceRepository;
	private final ScheduleRepository scheduleRepository;
	private final ScheduleSeatRepository scheduleSeatRepository;
	private final Clock clock;

	public ScheduleService(PerformanceRepository performanceRepository, ScheduleRepository scheduleRepository,
			ScheduleSeatRepository scheduleSeatRepository, Clock clock) {
		this.performanceRepository = performanceRepository;
		this.scheduleRepository = scheduleRepository;
		this.scheduleSeatRepository = scheduleSeatRepository;
		this.clock = clock;
	}

	@Transactional(readOnly = true)
	public ScheduleListResponse getSchedules(Long performanceId) {
		if (!performanceRepository.existsById(performanceId)) {
			throw new PerformanceNotFoundException(performanceId);
		}
		return ScheduleListResponse.of(performanceId,
				scheduleRepository.findByPerformanceIdOrderByStartsAt(performanceId));
	}

	@Transactional(readOnly = true)
	public ScheduleSeatsResponse getSeats(Long scheduleId) {
		if (!scheduleRepository.existsById(scheduleId)) {
			throw new ScheduleNotFoundException(scheduleId);
		}
		return ScheduleSeatsResponse.of(scheduleId, scheduleSeatRepository.findAllWithSeat(scheduleId),
				LocalDateTime.now(clock));
	}

}
