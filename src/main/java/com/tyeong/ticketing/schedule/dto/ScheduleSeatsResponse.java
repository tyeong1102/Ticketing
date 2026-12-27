package com.tyeong.ticketing.schedule.dto;

import com.tyeong.ticketing.schedule.domain.ScheduleSeat;
import com.tyeong.ticketing.venue.domain.Seat;
import java.time.LocalDateTime;
import java.util.List;

/** 회차별 좌석 조회 응답 (스펙 002). 선점할 때는 scheduleSeatId를 쓴다. */
public record ScheduleSeatsResponse(Long scheduleId, List<Item> seats) {

	public record Item(Long scheduleSeatId, String section, String row, int number, int price, Status status) {
	}

	/** 예매 완료 상태는 004에서 추가한다. */
	public enum Status {
		AVAILABLE, HELD
	}

	public static ScheduleSeatsResponse of(Long scheduleId, List<ScheduleSeat> scheduleSeats, LocalDateTime now) {
		return new ScheduleSeatsResponse(scheduleId, scheduleSeats.stream()
				.map(scheduleSeat -> toItem(scheduleSeat, now))
				.toList());
	}

	private static Item toItem(ScheduleSeat scheduleSeat, LocalDateTime now) {
		Seat seat = scheduleSeat.getSeat();
		return new Item(scheduleSeat.getId(), seat.getSection(), seat.getRowLabel(), seat.getSeatNumber(),
				scheduleSeat.getPrice(), scheduleSeat.isHeldAt(now) ? Status.HELD : Status.AVAILABLE);
	}

}
