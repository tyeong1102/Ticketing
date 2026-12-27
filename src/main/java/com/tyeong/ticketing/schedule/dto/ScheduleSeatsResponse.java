package com.tyeong.ticketing.schedule.dto;

import com.tyeong.ticketing.schedule.domain.ScheduleSeat;
import com.tyeong.ticketing.venue.domain.Seat;
import java.util.List;

/** 회차별 좌석 조회 응답 (스펙 002). 선점할 때는 scheduleSeatId를 쓴다. */
public record ScheduleSeatsResponse(Long scheduleId, List<Item> seats) {

	public record Item(Long scheduleSeatId, String section, String row, int number, int price) {
	}

	public static ScheduleSeatsResponse of(Long scheduleId, List<ScheduleSeat> scheduleSeats) {
		return new ScheduleSeatsResponse(scheduleId, scheduleSeats.stream()
				.map(ScheduleSeatsResponse::toItem)
				.toList());
	}

	private static Item toItem(ScheduleSeat scheduleSeat) {
		Seat seat = scheduleSeat.getSeat();
		return new Item(scheduleSeat.getId(), seat.getSection(), seat.getRowLabel(), seat.getSeatNumber(),
				scheduleSeat.getPrice());
	}

}
