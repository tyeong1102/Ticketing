package com.tyeong.ticketing.schedule.controller;

import com.tyeong.ticketing.schedule.dto.ScheduleListResponse;
import com.tyeong.ticketing.schedule.dto.ScheduleSeatsResponse;
import com.tyeong.ticketing.schedule.service.ScheduleService;
import jakarta.validation.constraints.Positive;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class ScheduleController {

	private final ScheduleService scheduleService;

	public ScheduleController(ScheduleService scheduleService) {
		this.scheduleService = scheduleService;
	}

	@GetMapping("/performances/{performanceId}/schedules")
	public ScheduleListResponse getSchedules(
			@PathVariable @Positive(message = "공연 ID는 1 이상이어야 합니다.") Long performanceId) {
		return scheduleService.getSchedules(performanceId);
	}

	@GetMapping("/schedules/{scheduleId}/seats")
	public ScheduleSeatsResponse getSeats(
			@PathVariable @Positive(message = "회차 ID는 1 이상이어야 합니다.") Long scheduleId) {
		return scheduleService.getSeats(scheduleId);
	}

}
