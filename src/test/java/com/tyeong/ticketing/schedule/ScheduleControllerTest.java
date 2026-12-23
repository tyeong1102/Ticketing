package com.tyeong.ticketing.schedule;

import static org.mockito.BDDMockito.then;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.tyeong.ticketing.schedule.controller.ScheduleController;
import com.tyeong.ticketing.schedule.service.ScheduleService;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/** 스펙 002 테스트 계획 T6. 웹 계층만 띄운다. */
@WebMvcTest(ScheduleController.class)
class ScheduleControllerTest {

	@Autowired
	MockMvc mockMvc;

	@MockitoBean
	ScheduleService scheduleService;

	// T6
	@ParameterizedTest
	@ValueSource(strings = {
			"/api/schedules/abc/seats",
			"/api/schedules/0/seats",
			"/api/performances/abc/schedules",
			"/api/performances/0/schedules"
	})
	void ID_형식이_잘못되면_400을_반환한다(String path) throws Exception {
		mockMvc.perform(get(path))
				.andExpect(status().isBadRequest())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.instance").value(path));

		then(scheduleService).shouldHaveNoInteractions();
	}

}
