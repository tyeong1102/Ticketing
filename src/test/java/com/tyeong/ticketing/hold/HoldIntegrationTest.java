package com.tyeong.ticketing.hold;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.tyeong.ticketing.TestcontainersConfiguration;
import com.tyeong.ticketing.support.TestData;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Arrays;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/**
 * 스펙 003 테스트 계획 T1, T6~T12, T14 (한 번에 한 요청씩). 동시 요청은 {@link HoldConcurrencyTest}에서 다룬다.
 * 만료는 sleep으로 기다리지 않고 시계를 옮겨서 확인한다.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class HoldIntegrationTest {

	private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 24, 19, 0);
	private static final LocalDateTime EXPIRES_AT = NOW.plusMinutes(5);
	private static final long ALICE = 1;
	private static final long BOB = 2;

	@Autowired
	MockMvc mockMvc;

	@Autowired
	JdbcTemplate jdbcTemplate;

	@Autowired
	MovableClock clock;

	TestData data;
	Long venueId;
	Long performanceId;
	Long scheduleId;
	Long seat1;
	Long seat2;
	Long seat3;

	@BeforeEach
	void setUp() {
		clock.moveTo(NOW);
		data = new TestData(jdbcTemplate, clock);
		venueId = data.venue();
		performanceId = data.performance(venueId);
		scheduleId = data.schedule(performanceId, NOW.plusDays(1));
		seat1 = data.scheduleSeat(scheduleId, data.seat(venueId, "A", "1", 1), 100_000);
		seat2 = data.scheduleSeat(scheduleId, data.seat(venueId, "A", "1", 2), 100_000);
		seat3 = data.scheduleSeat(scheduleId, data.seat(venueId, "A", "1", 3), 100_000);
	}

	// T1
	@Test
	void 빈_좌석_2개를_선점하면_5분_뒤_만료되고_조회하면_HELD로_보인다() throws Exception {
		hold(ALICE, seat1, seat2)
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.scheduleId").value(scheduleId))
				.andExpect(jsonPath("$.scheduleSeatIds[0]").value(seat1))
				.andExpect(jsonPath("$.scheduleSeatIds[1]").value(seat2))
				.andExpect(jsonPath("$.expiresAt").value("2026-12-24T19:05:00"));

		assertStatuses("HELD", "HELD", "AVAILABLE");
		// DB에 저장된 시각도 응답과 같아야 한다 (시간대 변환이 끼어들면 여기서 어긋난다).
		assertThat(expiresAtInDb(seat1)).isEqualTo("2026-12-24 19:05:00.000000");
	}

	// T6
	@Test
	void 만료_직전에는_다른_사용자가_선점할_수_없고_만료_시각부터는_선점할_수_있다() throws Exception {
		hold(ALICE, seat1).andExpect(status().isCreated());

		clock.moveTo(EXPIRES_AT.minusNanos(1_000)); // DB가 구분하는 가장 작은 단위(1마이크로초) 전
		assertStatuses("HELD", "AVAILABLE", "AVAILABLE");
		hold(BOB, seat1).andExpect(status().isConflict());

		clock.moveTo(EXPIRES_AT);
		assertStatuses("AVAILABLE", "AVAILABLE", "AVAILABLE");
		hold(BOB, seat1).andExpect(status().isCreated());
	}

	// T7
	@Test
	void 두_좌석_중_하나라도_선점되어_있으면_모두_실패한다() throws Exception {
		hold(BOB, seat2).andExpect(status().isCreated());

		hold(ALICE, seat1, seat2).andExpect(status().isConflict());

		assertStatuses("AVAILABLE", "HELD", "AVAILABLE");
	}

	// T8
	@Test
	void 한_회차에서_2석을_넘으면_실패하고_다른_회차에서는_선점할_수_있다() throws Exception {
		Long otherSchedule = data.schedule(performanceId, NOW.plusDays(2));
		Long otherSeat = data.scheduleSeat(otherSchedule, data.seat(venueId, "B", "1", 1), 100_000);
		hold(ALICE, seat1).andExpect(status().isCreated());
		hold(ALICE, seat2).andExpect(status().isCreated());

		hold(ALICE, seat3).andExpect(status().isConflict());
		holdIn(otherSchedule, ALICE, otherSeat).andExpect(status().isCreated());
	}

	// T9
	@Test
	void 만료된_좌석은_2석_제한에_포함되지_않는다() throws Exception {
		hold(ALICE, seat1, seat2).andExpect(status().isCreated());

		clock.moveTo(EXPIRES_AT);

		hold(ALICE, seat2, seat3).andExpect(status().isCreated());
	}

	// T10
	@Test
	void 이미_시작한_회차의_좌석은_선점할_수_없다() throws Exception {
		clock.moveTo(NOW.plusDays(1)); // 시작 시각과 같으면 시작한 것이다

		hold(ALICE, seat1).andExpect(status().isConflict());
	}

	// T10
	@Test
	void 없는_회차나_다른_회차의_좌석을_선점하면_404를_반환한다() throws Exception {
		Long otherSchedule = data.schedule(performanceId, NOW.plusDays(2));
		Long otherSeat = data.scheduleSeat(otherSchedule, data.seat(venueId, "B", "1", 1), 100_000);

		holdIn(Long.MAX_VALUE, ALICE, seat1).andExpect(status().isNotFound());
		hold(ALICE, seat1, otherSeat).andExpect(status().isNotFound());
		assertStatuses("AVAILABLE", "AVAILABLE", "AVAILABLE");
	}

	// T11
	@Test
	void 해제하면_내_선점만_풀리고_다른_사용자가_선점할_수_있다() throws Exception {
		hold(ALICE, seat1).andExpect(status().isCreated());
		hold(BOB, seat2).andExpect(status().isCreated());

		release(ALICE);

		assertStatuses("AVAILABLE", "HELD", "AVAILABLE");
		hold(BOB, seat1).andExpect(status().isCreated());
	}

	// T12
	@Test
	void 내가_선점한_좌석을_다시_요청하면_실패하고_만료_시각은_그대로다() throws Exception {
		hold(ALICE, seat1).andExpect(status().isCreated());

		clock.moveTo(NOW.plusMinutes(3));

		hold(ALICE, seat1).andExpect(status().isConflict());
		assertThat(expiresAtInDb(seat1)).isEqualTo("2026-12-24 19:05:00.000000");
	}

	// T14
	@Test
	void 선점과_해제는_이력에_남고_실패한_선점은_남지_않는다() throws Exception {
		hold(ALICE, seat1).andExpect(status().isCreated());
		hold(BOB, seat1).andExpect(status().isConflict());
		release(ALICE);

		assertThat(jdbcTemplate.queryForList("""
				SELECT CONCAT(user_id, ' ', action, ' ', COALESCE(expires_at, '-'))
				FROM seat_hold_history WHERE schedule_seat_id = ? ORDER BY id
				""", String.class, seat1))
				.containsExactly("1 HELD 2026-12-24 19:05:00.000000", "1 RELEASED -");
	}

	private ResultActions hold(long userId, Long... seatIds) throws Exception {
		return holdIn(scheduleId, userId, seatIds);
	}

	private ResultActions holdIn(Long scheduleId, long userId, Long... seatIds) throws Exception {
		return mockMvc.perform(post("/api/schedules/{scheduleId}/holds", scheduleId)
				.header("X-User-Id", userId)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"scheduleSeatIds\": " + Arrays.toString(seatIds) + "}"));
	}

	private void release(long userId) throws Exception {
		mockMvc.perform(delete("/api/schedules/{scheduleId}/holds", scheduleId).header("X-User-Id", userId))
				.andExpect(status().isNoContent());
	}

	/** seat1, seat2, seat3 순서로 조회 API의 status를 확인한다. */
	private void assertStatuses(String... expected) throws Exception {
		ResultActions result = mockMvc.perform(get("/api/schedules/{scheduleId}/seats", scheduleId));
		for (int i = 0; i < expected.length; i++) {
			result.andExpect(jsonPath("$.seats[" + i + "].status").value(expected[i]));
		}
	}

	/** 드라이버의 시간 변환을 거치지 않도록 DB가 만든 문자열로 읽는다. */
	private String expiresAtInDb(Long scheduleSeatId) {
		return jdbcTemplate.queryForObject(
				"SELECT CAST(hold_expires_at AS CHAR) FROM schedule_seat WHERE id = ?", String.class, scheduleSeatId);
	}

	/** 원하는 시각으로 옮길 수 있는 시계. 앱의 Clock 빈을 대신한다. */
	static class MovableClock extends Clock {

		private static final ZoneId ZONE = ZoneId.of("Asia/Seoul");

		private volatile Instant instant = NOW.atZone(ZONE).toInstant();

		void moveTo(LocalDateTime dateTime) {
			instant = dateTime.atZone(ZONE).toInstant();
		}

		@Override
		public Instant instant() {
			return instant;
		}

		@Override
		public ZoneId getZone() {
			return ZONE;
		}

		@Override
		public Clock withZone(ZoneId zone) {
			throw new UnsupportedOperationException();
		}

	}

	@TestConfiguration(proxyBeanMethods = false)
	static class ClockConfig {

		@Bean
		@Primary
		MovableClock movableClock() {
			return new MovableClock();
		}

	}

}
