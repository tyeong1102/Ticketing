package com.tyeong.ticketing.hold;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import com.tyeong.ticketing.TestcontainersConfiguration;
import com.tyeong.ticketing.support.TestData;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.stream.IntStream;
import javax.sql.DataSource;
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
 * 스펙 003 테스트 계획 T2~T5, T15. 실제 동시 요청을 만들고 결과를 DB에서 다시 세어 확인한다.
 * <p>
 * 좌석 행에는 선점자를 한 명만 적을 수 있어서, 여러 명이 성공하고 서로 덮어써도 좌석만 보면 정상으로 보인다.
 * 그래서 성공할 때마다 한 줄씩 쌓이는 이력도 함께 센다.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class HoldConcurrencyTest {

	private static final int CREATED = 201;
	private static final int CONFLICT = 409;
	private static final int SERVICE_UNAVAILABLE = 503;

	@Autowired
	MockMvc mockMvc;

	@Autowired
	JdbcTemplate jdbcTemplate;

	@Autowired
	DataSource dataSource;

	@Autowired
	Clock clock;

	TestData data;
	Long venueId;
	Long scheduleId;

	@BeforeEach
	void setUp() {
		data = new TestData(jdbcTemplate, clock);
		venueId = data.venue();
		scheduleId = data.schedule(data.performance(venueId), LocalDateTime.now(clock).plusDays(1));
	}

	// T2
	@Test
	void 같은_좌석에_100명이_동시에_선점하면_1명만_성공한다() throws Exception {
		Long seatId = scheduleSeat(1);

		List<Integer> statuses = runConcurrently(IntStream.rangeClosed(1, 100)
				.mapToObj(userId -> holdRequest(userId, seatId))
				.toList());

		assertOnlyOneSucceeded(statuses, seatId);
	}

	// T3
	@Test
	void 만료된_좌석에_100명이_동시에_선점하면_1명만_성공한다() throws Exception {
		Long seatId = scheduleSeat(1);
		jdbcTemplate.update("UPDATE schedule_seat SET held_by = 999, hold_expires_at = ? WHERE id = ?",
				LocalDateTime.now(clock).minusMinutes(1), seatId);

		List<Integer> statuses = runConcurrently(IntStream.rangeClosed(1, 100)
				.mapToObj(userId -> holdRequest(userId, seatId))
				.toList());

		assertOnlyOneSucceeded(statuses, seatId);
	}

	// T4
	@Test
	void 한_사용자가_좌석_10개를_동시에_선점하면_2개만_성공한다() throws Exception {
		List<Callable<Integer>> requests = IntStream.rangeClosed(1, 10)
				.mapToObj(number -> holdRequest(1, scheduleSeat(number)))
				.toList();

		List<Integer> statuses = runConcurrently(requests);

		assertThat(statuses).containsOnly(CREATED, CONFLICT);
		assertThat(statuses).filteredOn(status -> status == CREATED).hasSize(2);
		assertThat(countHeldSeats(1)).isEqualTo(2);
	}

	// T5
	@Test
	void 두_사용자가_같은_좌석_2개를_반대_순서로_동시에_선점하면_1명만_모두_성공한다() throws Exception {
		for (int round = 1; round <= 20; round++) {
			Long seatA = scheduleSeat(round * 2 - 1);
			Long seatB = scheduleSeat(round * 2);
			long user1 = round * 2L - 1; // 2석 제한에 걸리지 않게 반복마다 다른 사용자를 쓴다
			long user2 = round * 2L;

			List<Integer> statuses = runConcurrently(List.of(
					holdRequest(user1, seatA, seatB),
					holdRequest(user2, seatB, seatA)));

			assertThat(statuses).as("%d번째 반복", round).containsExactlyInAnyOrder(CREATED, CONFLICT);
			long winner = statuses.get(0) == CREATED ? user1 : user2;
			assertThat(countHeldSeats(winner)).as("%d번째 반복, 성공한 사용자의 좌석", round).isEqualTo(2);
			assertThat(countHistory(seatA) + countHistory(seatB)).as("%d번째 반복, 이력", round).isEqualTo(2);
		}
	}

	// T15
	@Test
	void 다른_트랜잭션이_좌석을_오래_잠그고_있으면_3초쯤_기다린_뒤_503을_반환한다() throws Exception {
		Long seatId = scheduleSeat(1);

		try (Connection connection = dataSource.getConnection()) {
			connection.setAutoCommit(false);
			try (PreparedStatement lock = connection.prepareStatement(
					"SELECT id FROM schedule_seat WHERE id = ? FOR UPDATE")) {
				lock.setLong(1, seatId);
				lock.executeQuery();

				long startedAt = System.nanoTime();
				int status = holdRequest(1, seatId).call();
				Duration waited = Duration.ofNanos(System.nanoTime() - startedAt);

				assertThat(status).isEqualTo(SERVICE_UNAVAILABLE);
				assertThat(waited).isBetween(Duration.ofSeconds(2), Duration.ofSeconds(10));
			}
			finally {
				connection.rollback();
				connection.setAutoCommit(true);
			}
		}

		assertThat(countHistory(seatId)).isZero();
		assertThat(holdRequest(1, seatId).call()).as("락이 풀리면 다시 선점할 수 있다").isEqualTo(CREATED);
	}

	private void assertOnlyOneSucceeded(List<Integer> statuses, Long seatId) {
		assertThat(statuses).containsOnly(CREATED, CONFLICT);
		assertThat(statuses).filteredOn(status -> status == CREATED).hasSize(1);
		assertThat(countHistory(seatId)).isEqualTo(1);
		long winner = statuses.indexOf(CREATED) + 1L;
		assertThat(countHeldSeats(winner)).isEqualTo(1);
	}

	/** 모든 스레드가 준비될 때까지 기다렸다가 한꺼번에 시작시키고, HTTP 상태 코드를 요청 순서대로 돌려준다. */
	private static List<Integer> runConcurrently(List<Callable<Integer>> requests) throws Exception {
		CountDownLatch ready = new CountDownLatch(requests.size());
		CountDownLatch start = new CountDownLatch(1);
		try (ExecutorService executor = Executors.newFixedThreadPool(requests.size())) {
			List<Future<Integer>> futures = new ArrayList<>();
			for (Callable<Integer> request : requests) {
				futures.add(executor.submit(() -> {
					ready.countDown();
					start.await();
					return request.call();
				}));
			}
			boolean allReady = ready.await(10, TimeUnit.SECONDS);
			start.countDown();
			assertThat(allReady).isTrue();

			List<Integer> statuses = new ArrayList<>();
			for (Future<Integer> future : futures) {
				statuses.add(future.get(60, TimeUnit.SECONDS));
			}
			return statuses;
		}
	}

	private Callable<Integer> holdRequest(long userId, Long... seatIds) {
		return () -> mockMvc.perform(post("/api/schedules/{scheduleId}/holds", scheduleId)
						.header("X-User-Id", userId)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"scheduleSeatIds\": " + Arrays.toString(seatIds) + "}"))
				.andReturn().getResponse().getStatus();
	}

	private Long scheduleSeat(int number) {
		return data.scheduleSeat(scheduleId, data.seat(venueId, "A", "1", number), 100_000);
	}

	private int countHeldSeats(long userId) {
		return jdbcTemplate.queryForObject("""
				SELECT COUNT(*) FROM schedule_seat
				WHERE schedule_id = ? AND held_by = ? AND hold_expires_at > ?
				""", Integer.class, scheduleId, userId, LocalDateTime.now(clock));
	}

	private int countHistory(Long scheduleSeatId) {
		return jdbcTemplate.queryForObject(
				"SELECT COUNT(*) FROM seat_hold_history WHERE schedule_seat_id = ? AND action = 'HELD'",
				Integer.class, scheduleSeatId);
	}

}
