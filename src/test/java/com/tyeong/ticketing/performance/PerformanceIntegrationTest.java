package com.tyeong.ticketing.performance;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.tyeong.ticketing.TestcontainersConfiguration;
import java.sql.SQLException;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataAccessException;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.simple.SimpleJdbcInsert;
import org.springframework.test.web.servlet.MockMvc;

/**
 * 스펙 001 테스트 계획 T1, T2, T4. 실제 MySQL 8.4(Testcontainers)에서 실행한다.
 * <p>
 * 앱 전체를 띄우고(@SpringBootTest), 실제 HTTP 서버 대신 MockMvc로 요청을 보낸다.
 * 테이블은 Flyway가 만든다. 그래서 이 테스트가 통과하면 Flyway SQL, 엔티티 매핑(ddl-auto=validate),
 * Controller → Service → Repository → MySQL 경로가 함께 검증된다.
 * <p>
 * 테스트 데이터는 지우지 않는다. 각 테스트가 자기가 넣은 행의 ID만 쓰므로 서로 영향을 주지 않는다.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class PerformanceIntegrationTest {

	@Autowired
	MockMvc mockMvc;

	@Autowired
	JdbcTemplate jdbcTemplate;

	// ADR 003 규칙 2: LocalDateTime.now()는 인자 없이 부르지 않는다. 앱과 같은 Clock(Asia/Seoul)을 쓴다.
	@Autowired
	Clock clock;

	// T1
	@Test
	void 공연을_저장한_뒤_ID로_조회하면_200과_공연_정보를_반환한다() throws Exception {
		// given: 공연 한 건을 SQL로 직접 저장한다.
		// 엔티티·Repository로 저장하지 않는 이유: 조회 기능만 검증하려고. 저장 코드에 버그가 있어도
		// 이 테스트가 그 영향을 받지 않는다.
		Long id = insertPerformance("뮤지컬 예시", "공연 소개", 150);

		// when & then
		mockMvc.perform(get("/api/performances/{performanceId}", id))
				.andExpect(status().isOk())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
				.andExpect(jsonPath("$.id").value(id))
				.andExpect(jsonPath("$.title").value("뮤지컬 예시"))
				.andExpect(jsonPath("$.description").value("공연 소개"))
				.andExpect(jsonPath("$.runningTimeMinutes").value(150))
				// 내부 관리용 필드는 응답에 나오면 안 된다 (스펙 4장).
				// 엔티티를 그대로 반환하는 실수를 잡는다.
				.andExpect(jsonPath("$.createdAt").doesNotExist())
				.andExpect(jsonPath("$.updatedAt").doesNotExist());
	}

	// T6
	@Test
	void 설명이_없는_공연을_조회하면_description을_null로_반환한다() throws Exception {
		// given: description이 NULL인 공연 (스펙 5장 엣지 케이스)
		Long id = insertPerformance("설명 없는 공연", null, 90);

		// when & then
		mockMvc.perform(get("/api/performances/{performanceId}", id))
				.andExpect(status().isOk())
				// 필드가 빠지는 것과 null로 오는 것은 다르다. 스펙은 "description": null을 요구한다.
				// hasJsonPath()는 값이 null이어도 키가 있으면 통과하고, 키가 없으면 실패한다.
				.andExpect(jsonPath("$.description").hasJsonPath())
				.andExpect(jsonPath("$.description").value(nullValue()));
	}

	// T2
	@Test
	void 존재하지_않는_공연을_조회하면_404를_반환한다() throws Exception {
		// given: 확실히 없는 ID. 1 이상이라 입력 검증(400)은 통과하고, DB 조회까지 간다.
		// Long.MAX_VALUE는 AUTO_INCREMENT로 만들어질 수 없어 다른 테스트 데이터와 겹치지 않는다.
		long missingId = Long.MAX_VALUE;

		// when & then
		mockMvc.perform(get("/api/performances/{performanceId}", missingId))
				.andExpect(status().isNotFound())
				// ProblemDetail 형식인지 확인 (RFC 9457의 미디어 타입)
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.status").value(404))
				// instance: 어느 요청에서 난 오류인지 (스펙 4장)
				.andExpect(jsonPath("$.instance").value("/api/performances/" + missingId))
				// 문구 전체를 고정하면 문구만 바꿔도 테스트가 깨진다. 어떤 ID를 못 찾았는지만 확인한다.
				.andExpect(jsonPath("$.detail", containsString(String.valueOf(missingId))));
	}

	// T4
	@Test
	void 실행_시간이_0인_공연은_DB_CHECK_제약으로_저장이_거부된다() {
		// when: 앱의 검증을 거치지 않고 SQL로 직접 넣는다.
		// 앱 검증에 구멍이 생겨도 DB가 마지막으로 막아 주는지 확인하는 테스트다 (이중 보호).
		// then: 다른 NOT NULL 컬럼은 모두 채웠으므로, 실패 원인은 CHECK 제약뿐이어야 한다.
		assertThatThrownBy(() -> insertPerformance("실행 시간 0인 공연", null, 0))
				.isInstanceOf(DataAccessException.class)
				// MySQL 오류 코드 3819 = "Check constraint ... is violated".
				// 예외 종류만 보면 NOT NULL 위반 등 다른 이유로 실패해도 통과해 버리므로 코드까지 확인한다.
				.rootCause()
				.isInstanceOfSatisfying(SQLException.class,
						e -> assertThat(e.getErrorCode()).isEqualTo(3819));
	}

	/**
	 * performance 테이블에 한 행을 넣고 생성된 ID를 돌려준다.
	 * created_at·updated_at은 NOT NULL이라 직접 채운다 (JPA Auditing을 거치지 않으므로).
	 */
	private Long insertPerformance(String title, String description, int runningTimeMinutes) {
		LocalDateTime now = LocalDateTime.now(clock);
		// Map.of()는 null 값을 넣으면 예외가 나서, description(NULL 허용)을 그대로 넣으려고 HashMap을 쓴다.
		Map<String, Object> row = new HashMap<>();
		row.put("title", title);
		row.put("description", description);
		row.put("running_time_minutes", runningTimeMinutes);
		row.put("created_at", now);
		row.put("updated_at", now);

		Number key = new SimpleJdbcInsert(jdbcTemplate)
				.withTableName("performance")
				.usingColumns("title", "description", "running_time_minutes", "created_at", "updated_at")
				.usingGeneratedKeyColumns("id")
				.executeAndReturnKey(row);
		return key.longValue();
	}

}
