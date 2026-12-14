package com.tyeong.ticketing.performance;

import static org.junit.jupiter.api.Assertions.fail;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.web.servlet.MockMvc;

/**
 * 스펙 001 테스트 계획 T3, T5. 웹 계층만 띄우고 DB·Docker 없이 실행한다.
 * <p>
 * 골격만 있다. 각 테스트의 본문은 사용자가 작성한다.
 * <p>
 * 구현 후 할 일:
 * <ul>
 *   <li>{@code @WebMvcTest(PerformanceController.class)}로 대상 컨트롤러 지정</li>
 *   <li>{@code @MockitoBean PerformanceService}로 Service를 대역으로 교체 (T5에서 예외를 던지게 함)</li>
 * </ul>
 */
@WebMvcTest
class PerformanceControllerTest {

	@Autowired
	MockMvc mockMvc;

	// T3
	@Test
	void 공연_ID가_숫자가_아니면_400을_반환한다() throws Exception {
		// when: GET /api/performances/abc
		// then: 400, ProblemDetail 형식
		fail("T3 아직 작성하지 않음");
	}

	// T3
	@Test
	void 공연_ID가_1_미만이면_400을_반환한다() throws Exception {
		// when: GET /api/performances/0
		// then: 400, ProblemDetail 형식
		fail("T3 아직 작성하지 않음");
	}

	// T3
	@Test
	void 공연_ID가_Long_범위를_넘으면_400을_반환한다() throws Exception {
		// when: GET /api/performances/99999999999999999999
		// then: 400, ProblemDetail 형식
		fail("T3 아직 작성하지 않음");
	}

	// T5
	@Test
	void 예상하지_못한_예외가_발생하면_500을_반환하고_내부_정보를_노출하지_않는다() throws Exception {
		// given: Service가 SQL이 담긴 메시지의 예외를 던짐
		// when: GET /api/performances/1
		// then: 500, ProblemDetail 형식, 응답 본문에 예외 메시지·SQL·스택 트레이스 없음
		fail("T5 아직 작성하지 않음");
	}

}
