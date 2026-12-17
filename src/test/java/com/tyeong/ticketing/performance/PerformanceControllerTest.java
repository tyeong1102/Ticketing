package com.tyeong.ticketing.performance;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.startsWith;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.tyeong.ticketing.performance.controller.PerformanceController;
import com.tyeong.ticketing.performance.service.PerformanceService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.RequestBuilder;
import org.springframework.test.web.servlet.ResultActions;

/**
 * 스펙 001 테스트 계획 T3, T5. 웹 계층만 띄우고 DB·Docker 없이 실행한다.
 * <p>
 * {@code @WebMvcTest}는 Controller와 {@code @RestControllerAdvice}(예외 처리기) 같은 웹 계층 빈만 만든다.
 * Service·Repository·DB는 뜨지 않으므로, Controller가 의존하는 Service는 {@code @MockitoBean}으로 가짜를 넣는다.
 * 그래서 빠르고, "요청 해석과 오류 응답"만 따로 검증할 수 있다.
 * <p>
 * 이 테스트가 정하는 구현 인터페이스: {@code PerformanceService#getPerformance(Long)}
 */
@WebMvcTest(PerformanceController.class)
class PerformanceControllerTest {

	@Autowired
	MockMvc mockMvc;

	@MockitoBean
	PerformanceService performanceService;

	// T3: 숫자가 아님 → 타입 변환 실패
	@Test
	void 공연_ID가_숫자가_아니면_400을_반환한다() throws Exception {
		assertBadRequest(get("/api/performances/abc"));
	}

	// T3: 1 미만 → 검증(@Positive) 실패
	@Test
	void 공연_ID가_1_미만이면_400을_반환한다() throws Exception {
		assertBadRequest(get("/api/performances/0"));
	}

	// T3: Long 범위 초과 → 타입 변환 실패 (숫자처럼 보이지만 Long에 담기지 않음)
	@Test
	void 공연_ID가_Long_범위를_넘으면_400을_반환한다() throws Exception {
		assertBadRequest(get("/api/performances/99999999999999999999"));
	}

	// T5
	@Test
	void 예상하지_못한_예외가_발생하면_500을_반환하고_내부_정보를_노출하지_않는다() throws Exception {
		// given: DB 오류처럼 SQL과 테이블 이름이 담긴 메시지의 예외를 Service가 던진다.
		String internalMessage = "SELECT * FROM performance WHERE id = 1; Communications link failure";
		given(performanceService.getPerformance(anyLong()))
				.willThrow(new IllegalStateException(internalMessage));

		// when & then
		mockMvc.perform(get("/api/performances/1"))
				.andExpect(status().isInternalServerError())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.status").value(500))
				.andExpect(jsonPath("$.instance").value("/api/performances/1"))
				// 막으려는 실수: 예외 처리기가 e.getMessage()를 detail에 그대로 넣는 것
				.andExpect(content().string(not(containsString("SELECT"))))
				.andExpect(content().string(not(containsString("Communications link failure"))))
				// 스택 트레이스나 예외 클래스 이름이 응답 필드로 나가지 않는지
				.andExpect(jsonPath("$.trace").doesNotExist())
				.andExpect(jsonPath("$.exception").doesNotExist())
				.andExpect(content().string(not(containsString("IllegalStateException"))));
	}

	/**
	 * T3 공통 검증. 400 + ProblemDetail 형식이고, 잘못된 요청은 Service까지 가지 않아야 한다.
	 * <p>
	 * 세 경우는 서로 다른 예외(타입 변환 실패 / 검증 실패)로 들어오지만 같은 형식으로 응답해야 한다 (스펙 Q3).
	 * 그래서 검증 내용을 한곳에 모아, 셋이 정말 같은 응답인지 확인한다.
	 */
	private void assertBadRequest(RequestBuilder request) throws Exception {
		ResultActions result = mockMvc.perform(request);

		result.andExpect(status().isBadRequest())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.status").value(400))
				.andExpect(jsonPath("$.detail").exists())
				// 세 경우 모두 다른 예외로 들어오지만 instance는 똑같이 채워져야 한다
				.andExpect(jsonPath("$.instance", startsWith("/api/performances/")));

		// 입력 단계에서 걸러졌다면 Service는 한 번도 호출되지 않아야 한다.
		then(performanceService).shouldHaveNoInteractions();
	}

}
