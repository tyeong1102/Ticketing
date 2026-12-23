package com.tyeong.ticketing.schedule.repository;

import com.tyeong.ticketing.schedule.domain.ScheduleSeat;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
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

}
