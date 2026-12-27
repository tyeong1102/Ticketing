package com.tyeong.ticketing.hold.service;

import com.tyeong.ticketing.hold.domain.SeatHoldHistory;
import com.tyeong.ticketing.hold.dto.HoldRequest;
import com.tyeong.ticketing.hold.dto.HoldResponse;
import com.tyeong.ticketing.hold.exception.HoldLimitExceededException;
import com.tyeong.ticketing.hold.exception.ScheduleAlreadyStartedException;
import com.tyeong.ticketing.hold.exception.SeatAlreadyHeldException;
import com.tyeong.ticketing.hold.repository.SeatHoldHistoryRepository;
import com.tyeong.ticketing.schedule.domain.Schedule;
import com.tyeong.ticketing.schedule.domain.ScheduleSeat;
import com.tyeong.ticketing.schedule.exception.ScheduleNotFoundException;
import com.tyeong.ticketing.schedule.exception.ScheduleSeatNotFoundException;
import com.tyeong.ticketing.schedule.repository.ScheduleRepository;
import com.tyeong.ticketing.schedule.repository.ScheduleSeatRepository;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class HoldService {

	private static final Duration HOLD_DURATION = Duration.ofMinutes(5);

	private final ScheduleRepository scheduleRepository;
	private final ScheduleSeatRepository scheduleSeatRepository;
	private final SeatHoldHistoryRepository historyRepository;
	private final Clock clock;

	public HoldService(ScheduleRepository scheduleRepository, ScheduleSeatRepository scheduleSeatRepository,
			SeatHoldHistoryRepository historyRepository, Clock clock) {
		this.scheduleRepository = scheduleRepository;
		this.scheduleSeatRepository = scheduleSeatRepository;
		this.historyRepository = historyRepository;
		this.clock = clock;
	}

	/**
	 * 좌석을 5분간 선점한다. 하나라도 실패하면 트랜잭션이 되돌려져 모두 실패한다 (R5).
	 * <p>
	 * TODO: 아직 동시 요청을 막지 않는다. HoldConcurrencyTest가 실패하는 것이 정상이다 (스펙 003 8장).
	 */
	@Transactional
	public HoldResponse hold(Long userId, Long scheduleId, List<Long> scheduleSeatIds) {
		LocalDateTime now = now();
		Schedule schedule = scheduleRepository.findById(scheduleId)
				.orElseThrow(() -> new ScheduleNotFoundException(scheduleId));
		if (!now.isBefore(schedule.getStartsAt())) {
			throw new ScheduleAlreadyStartedException(scheduleId);
		}

		List<ScheduleSeat> seats = scheduleSeatRepository.findByScheduleIdAndIdIn(scheduleId, scheduleSeatIds);
		if (seats.size() != scheduleSeatIds.size()) {
			throw new ScheduleSeatNotFoundException(scheduleId);
		}
		if (seats.stream().anyMatch(seat -> seat.isHeldAt(now))) {
			throw new SeatAlreadyHeldException();
		}

		int alreadyHeld = scheduleSeatRepository.findHeldByUser(scheduleId, userId, now).size();
		if (alreadyHeld + seats.size() > HoldRequest.MAX_SEATS) {
			throw new HoldLimitExceededException(HoldRequest.MAX_SEATS);
		}

		LocalDateTime expiresAt = now.plus(HOLD_DURATION);
		seats.forEach(seat -> seat.hold(userId, expiresAt));
		// 좌석 UPDATE를 이력 INSERT보다 먼저 보낸다.
		// 이력을 먼저 넣으면 외래키 확인 때문에 좌석 행에 공유 락이 걸려, 동시 요청끼리 교착 상태가 될 수 있다.
		scheduleSeatRepository.flush();
		historyRepository.saveAll(seats.stream()
				.map(seat -> SeatHoldHistory.held(seat, userId, expiresAt))
				.toList());

		return new HoldResponse(scheduleId, scheduleSeatIds, expiresAt);
	}

	/** 이 회차에서 내가 선점한 좌석을 모두 해제한다. 없으면 아무 일도 하지 않는다. */
	@Transactional
	public void release(Long userId, Long scheduleId) {
		if (!scheduleRepository.existsById(scheduleId)) {
			throw new ScheduleNotFoundException(scheduleId);
		}
		List<ScheduleSeat> seats = scheduleSeatRepository.findHeldByUser(scheduleId, userId, now());
		seats.forEach(ScheduleSeat::release);
		scheduleSeatRepository.flush();
		historyRepository.saveAll(seats.stream()
				.map(seat -> SeatHoldHistory.released(seat, userId))
				.toList());
	}

	/** DATETIME(6)에 저장되는 마이크로초까지만 쓴다. 응답의 만료 시각과 DB 값이 같아야 하기 때문이다. */
	private LocalDateTime now() {
		return LocalDateTime.now(clock).truncatedTo(ChronoUnit.MICROS);
	}

}
