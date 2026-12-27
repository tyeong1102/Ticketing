package com.tyeong.ticketing.hold;

import static org.mockito.BDDMockito.then;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.tyeong.ticketing.hold.controller.HoldController;
import com.tyeong.ticketing.hold.service.HoldService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** 스펙 003 테스트 계획 T13. 웹 계층만 띄운다. */
@WebMvcTest(HoldController.class)
class HoldControllerTest {

	private static final String PATH = "/api/schedules/10/holds";

	@Autowired
	MockMvc mockMvc;

	@MockitoBean
	HoldService holdService;

	// T13
	@ParameterizedTest
	@CsvSource(delimiter = '|', value = {
			"[]        | 좌석은 1~2개 선택할 수 있습니다.",
			"[1, 2, 3] | 좌석은 1~2개 선택할 수 있습니다.",
			"[1, 1]    | 같은 좌석을 두 번 선택할 수 없습니다.",
			"[0]       | 좌석 ID는 1 이상이어야 합니다.",
			"null      | 좌석을 선택해야 합니다."
	})
	void 좌석_목록이_잘못되면_400을_반환한다(String seatIds, String detail) throws Exception {
		mockMvc.perform(holdRequest(seatIds).header("X-User-Id", 1))
				.andExpect(status().isBadRequest())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.instance").value(PATH))
				.andExpect(jsonPath("$.detail").value(detail));

		then(holdService).shouldHaveNoInteractions();
	}

	// T13
	@ParameterizedTest
	@ValueSource(strings = {"abc", "0"})
	void 사용자_ID_헤더의_형식이_잘못되면_400을_반환한다(String userId) throws Exception {
		mockMvc.perform(holdRequest("[1]").header("X-User-Id", userId))
				.andExpect(status().isBadRequest());

		then(holdService).shouldHaveNoInteractions();
	}

	// T13
	@Test
	void 사용자_ID_헤더가_없으면_400을_반환한다() throws Exception {
		mockMvc.perform(holdRequest("[1]"))
				.andExpect(status().isBadRequest());

		then(holdService).shouldHaveNoInteractions();
	}

	private static MockHttpServletRequestBuilder holdRequest(String seatIds) {
		return post(PATH)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"scheduleSeatIds\": " + seatIds + "}");
	}

}
