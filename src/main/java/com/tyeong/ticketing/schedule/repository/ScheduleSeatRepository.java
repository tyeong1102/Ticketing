package com.tyeong.ticketing.schedule.repository;

import com.tyeong.ticketing.schedule.domain.ScheduleSeat;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface ScheduleSeatRepository extends JpaRepository<ScheduleSeat, Long> {

	/** join fetch로 좌석까지 한 번에 가져온다. 없으면 회차좌석마다 좌석을 따로 조회한다(N+1). */
	@Query("""
			select ss
			from ScheduleSeat ss
			join fetch ss.seat s
			where ss.schedule.id = :scheduleId
			order by s.section, s.rowLabel, s.seatNumber
			""")
	List<ScheduleSeat> findAllWithSeat(Long scheduleId);

	/** 다른 회차의 좌석 ID가 섞여 있으면 그 좌석은 결과에서 빠진다. */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	List<ScheduleSeat> findByScheduleIdAndIdIn(Long scheduleId, Collection<Long> ids);

	/** 이 회차에서 사용자가 지금 선점하고 있는 좌석. 만료된 것은 뺀다. */
	@Query("""
			select ss
			from ScheduleSeat ss
			where ss.schedule.id = :scheduleId
			  and ss.heldBy = :userId
			  and ss.holdExpiresAt > :now
			""")
	List<ScheduleSeat> findHeldByUser(Long scheduleId, Long userId, LocalDateTime now);

}
