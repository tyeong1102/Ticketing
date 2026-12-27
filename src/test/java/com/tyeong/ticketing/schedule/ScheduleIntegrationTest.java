package com.tyeong.ticketing.schedule;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.tyeong.ticketing.TestcontainersConfiguration;
import com.tyeong.ticketing.support.TestData;
import jakarta.persistence.EntityManagerFactory;
import java.sql.SQLException;
import java.time.Clock;
import java.time.LocalDateTime;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

/**
 * 스펙 002 테스트 계획 T1~T5, T7. 실제 MySQL 8.4(Testcontainers)에서 실행한다.
 * 테스트마다 공연장부터 새로 만들고 자기가 만든 ID만 조회하므로, 데이터를 지우지 않아도 서로 영향을 주지 않는다.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class ScheduleIntegrationTest {

	private static final LocalDateTime DAY1 = LocalDateTime.of(2026, 12, 24, 19, 0);
	private static final LocalDateTime DAY2 = LocalDateTime.of(2026, 12, 25, 19, 0);

	@Autowired
	MockMvc mockMvc;

	@Autowired
	JdbcTemplate jdbcTemplate;

	@Autowired
	Clock clock;

	@Autowired
	EntityManagerFactory entityManagerFactory;

	TestData data;
	Long venueId;
	Long performanceId;

	@BeforeEach
	void setUp() {
		data = new TestData(jdbcTemplate, clock);
		venueId = data.venue();
		performanceId = data.performance(venueId);
	}

	// T1
	@Test
	void 회차의_좌석을_구역_열_번호_순으로_반환한다() throws Exception {
		// given: 정렬 순서와 다르게 넣는다. 넣은 순서대로 나오면 실패해야 한다.
		Long scheduleId = data.schedule(performanceId, DAY1);
		Long b11 = data.scheduleSeat(scheduleId, data.seat(venueId, "B", "1", 1), 80_000);
		Long a21 = data.scheduleSeat(scheduleId, data.seat(venueId, "A", "2", 1), 100_000);
		Long a12 = data.scheduleSeat(scheduleId, data.seat(venueId, "A", "1", 2), 120_000);
		Long a11 = data.scheduleSeat(scheduleId, data.seat(venueId, "A", "1", 1), 120_000);

		mockMvc.perform(get("/api/schedules/{scheduleId}/seats", scheduleId))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.scheduleId").value(scheduleId))
				.andExpect(jsonPath("$.seats[*].scheduleSeatId",
						contains(a11.intValue(), a12.intValue(), a21.intValue(), b11.intValue())))
				.andExpect(jsonPath("$.seats[2].section").value("A"))
				.andExpect(jsonPath("$.seats[2].row").value("2"))
				.andExpect(jsonPath("$.seats[2].number").value(1))
				.andExpect(jsonPath("$.seats[2].price").value(100_000))
				.andExpect(jsonPath("$.seats[2].status").value("AVAILABLE"));
	}

	// T2
	@Test
	void 같은_좌석이_여러_회차에_있으면_요청한_회차의_것만_반환한다() throws Exception {
		Long seatId = data.seat(venueId, "A", "1", 1);
		Long day1 = data.schedule(performanceId, DAY1);
		Long day2 = data.schedule(performanceId, DAY2);
		data.scheduleSeat(day1, seatId, 120_000);
		Long day2Seat = data.scheduleSeat(day2, seatId, 90_000);

		mockMvc.perform(get("/api/schedules/{scheduleId}/seats", day2))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.seats", hasSize(1)))
				.andExpect(jsonPath("$.seats[0].scheduleSeatId").value(day2Seat))
				.andExpect(jsonPath("$.seats[0].price").value(90_000));
	}

	// T3
	@Test
	void 좌석이_없는_회차는_빈_배열을_반환한다() throws Exception {
		Long scheduleId = data.schedule(performanceId, DAY1);

		mockMvc.perform(get("/api/schedules/{scheduleId}/seats", scheduleId))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.seats", hasSize(0)));
	}

	// T3
	@Test
	void 존재하지_않는_회차의_좌석을_조회하면_404를_반환한다() throws Exception {
		assertNotFound("/api/schedules/" + Long.MAX_VALUE + "/seats");
	}

	// T4
	@Test
	void 좌석이_늘어나도_실행되는_쿼리_수는_같다() throws Exception {
		Long small = scheduleWithSeats("S", DAY1, 2);
		Long large = scheduleWithSeats("L", DAY2, 20);

		long smallCount = countQueries(small, 2);
		long largeCount = countQueries(large, 20);

		assertThat(smallCount).isPositive();
		assertThat(largeCount).isEqualTo(smallCount);
	}

	// T5
	@Test
	void 같은_회차에_같은_좌석을_두_번_넣으면_DB가_거부한다() {
		Long scheduleId = data.schedule(performanceId, DAY1);
		Long seatId = data.seat(venueId, "A", "1", 1);
		data.scheduleSeat(scheduleId, seatId, 120_000);

		// MySQL 오류 코드 1062 = 유니크 제약 위반. 어느 제약인지까지 확인한다.
		assertThatThrownBy(() -> data.scheduleSeat(scheduleId, seatId, 120_000))
				.rootCause()
				.isInstanceOfSatisfying(SQLException.class, e -> assertThat(e.getErrorCode()).isEqualTo(1062))
				.hasMessageContaining("uk_schedule_seat");
	}

	// T7
	@Test
	void 공연의_회차를_시작_시각_순으로_반환한다() throws Exception {
		Long day2 = data.schedule(performanceId, DAY2);
		Long day1 = data.schedule(performanceId, DAY1);
		data.schedule(data.performance(venueId), DAY1); // 다른 공연의 회차는 섞이면 안 된다

		mockMvc.perform(get("/api/performances/{performanceId}/schedules", performanceId))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.performanceId").value(performanceId))
				.andExpect(jsonPath("$.schedules[*].scheduleId", contains(day1.intValue(), day2.intValue())))
				.andExpect(jsonPath("$.schedules[0].startsAt").value("2026-12-24T19:00:00"));
	}

	// T7
	@Test
	void 회차가_없는_공연은_빈_배열을_반환한다() throws Exception {
		mockMvc.perform(get("/api/performances/{performanceId}/schedules", performanceId))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.schedules", hasSize(0)));
	}

	// T7
	@Test
	void 존재하지_않는_공연의_회차를_조회하면_404를_반환한다() throws Exception {
		assertNotFound("/api/performances/" + Long.MAX_VALUE + "/schedules");
	}

	private void assertNotFound(String path) throws Exception {
		mockMvc.perform(get(path))
				.andExpect(status().isNotFound())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.detail", containsString(String.valueOf(Long.MAX_VALUE))));
	}

	private Long scheduleWithSeats(String section, LocalDateTime startsAt, int seatCount) {
		Long scheduleId = data.schedule(performanceId, startsAt);
		for (int number = 1; number <= seatCount; number++) {
			data.scheduleSeat(scheduleId, data.seat(venueId, section, "1", number), 100_000);
		}
		return scheduleId;
	}

	/** 조회 한 번에 Hibernate가 실행한 SQL 수 */
	private long countQueries(Long scheduleId, int expectedSeats) throws Exception {
		Statistics statistics = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
		statistics.setStatisticsEnabled(true);
		statistics.clear();
		try {
			mockMvc.perform(get("/api/schedules/{scheduleId}/seats", scheduleId))
					.andExpect(status().isOk())
					.andExpect(jsonPath("$.seats", hasSize(expectedSeats)));
			return statistics.getPrepareStatementCount();
		}
		finally {
			statistics.setStatisticsEnabled(false);
		}
	}

}
