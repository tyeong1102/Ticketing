package com.tyeong.ticketing.support;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.simple.SimpleJdbcInsert;

/**
 * 통합 테스트용 데이터를 SQL로 직접 넣고 생성된 ID를 돌려준다.
 * 엔티티를 거치지 않으므로 저장 코드의 버그가 조회 테스트에 섞이지 않고, DB 제약도 그대로 확인할 수 있다.
 */
public class TestData {

	private final JdbcTemplate jdbcTemplate;
	private final Clock clock;

	public TestData(JdbcTemplate jdbcTemplate, Clock clock) {
		this.jdbcTemplate = jdbcTemplate;
		this.clock = clock;
	}

	public Long venue() {
		return insert("venue", row("name", "테스트 공연장"));
	}

	public Long performance(Long venueId, String title, String description, int runningTimeMinutes) {
		return insert("performance", row("venue_id", venueId, "title", title, "description", description,
				"running_time_minutes", runningTimeMinutes));
	}

	public Long performance(Long venueId) {
		return performance(venueId, "테스트 공연", null, 120);
	}

	public Long seat(Long venueId, String section, String rowLabel, int seatNumber) {
		return insert("seat", row("venue_id", venueId, "section", section, "row_label", rowLabel,
				"seat_number", seatNumber));
	}

	public Long schedule(Long performanceId, LocalDateTime startsAt) {
		return insert("schedule", row("performance_id", performanceId, "starts_at", startsAt));
	}

	public Long scheduleSeat(Long scheduleId, Long seatId, int price) {
		return insert("schedule_seat", row("schedule_id", scheduleId, "seat_id", seatId, "price", price));
	}

	/** Map.of()는 null 값을 넣을 수 없어 HashMap을 쓴다 (performance.description은 NULL 허용). */
	private static Map<String, Object> row(Object... keysAndValues) {
		Map<String, Object> row = new HashMap<>();
		for (int i = 0; i < keysAndValues.length; i += 2) {
			row.put((String) keysAndValues[i], keysAndValues[i + 1]);
		}
		return row;
	}

	/** created_at·updated_at은 JPA Auditing을 거치지 않으므로 여기서 채운다. */
	private Long insert(String table, Map<String, Object> row) {
		LocalDateTime now = LocalDateTime.now(clock);
		row.put("created_at", now);
		row.put("updated_at", now);
		return new SimpleJdbcInsert(jdbcTemplate)
				.withTableName(table)
				.usingColumns(row.keySet().toArray(String[]::new))
				.usingGeneratedKeyColumns("id")
				.executeAndReturnKey(row)
				.longValue();
	}

}
