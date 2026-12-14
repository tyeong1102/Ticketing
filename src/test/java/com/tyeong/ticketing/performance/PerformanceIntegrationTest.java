package com.tyeong.ticketing.performance;

import static org.junit.jupiter.api.Assertions.fail;

import com.tyeong.ticketing.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

/**
 * 스펙 001 테스트 계획 T1, T2, T4. 실제 MySQL 8.4(Testcontainers)에서 실행한다.
 * <p>
 * 골격만 있다. 각 테스트의 본문은 사용자가 작성한다.
 * 작성 전에는 fail()로 실패하게 두어, 비어 있는 테스트가 통과한 것처럼 보이지 않게 한다.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class PerformanceIntegrationTest {

	@Autowired
	MockMvc mockMvc;

	@Autowired
	JdbcTemplate jdbcTemplate;

	// T1
	@Test
	void 공연을_저장한_뒤_ID로_조회하면_200과_공연_정보를_반환한다() throws Exception {
		// given: 공연 한 건 저장
		// when: GET /api/performances/{id}
		// then: 200, 응답 필드 값 일치, createdAt·updatedAt은 응답에 없음
		fail("T1 아직 작성하지 않음");
	}

	// T2
	@Test
	void 존재하지_않는_공연을_조회하면_404를_반환한다() throws Exception {
		// given: 없는 ID
		// when: GET /api/performances/{없는 id}
		// then: 404, Content-Type application/problem+json, status·detail 필드
		fail("T2 아직 작성하지 않음");
	}

	// T4
	@Test
	void 실행_시간이_0인_공연은_DB_CHECK_제약으로_저장이_거부된다() {
		// given: running_time_minutes = 0 인 행
		// when: jdbcTemplate으로 INSERT (엔티티·앱 검증을 거치지 않음)
		// then: 예외 발생
		fail("T4 아직 작성하지 않음");
	}

}
