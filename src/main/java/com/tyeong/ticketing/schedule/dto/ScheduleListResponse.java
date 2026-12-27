package com.tyeong.ticketing.schedule.dto;

import com.tyeong.ticketing.schedule.domain.Schedule;
import java.time.LocalDateTime;
import java.util.List;

/** 공연의 회차 목록 응답 (스펙 002) */
public record ScheduleListResponse(Long performanceId, List<Item> schedules) {

	public record Item(Long scheduleId, LocalDateTime startsAt) {
	}

	public static ScheduleListResponse of(Long performanceId, List<Schedule> schedules) {
		return new ScheduleListResponse(performanceId, schedules.stream()
				.map(schedule -> new Item(schedule.getId(), schedule.getStartsAt()))
				.toList());
	}

}
