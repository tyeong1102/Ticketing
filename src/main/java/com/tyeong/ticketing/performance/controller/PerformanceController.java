package com.tyeong.ticketing.performance.controller;

import com.tyeong.ticketing.performance.dto.PerformanceResponse;
import com.tyeong.ticketing.performance.service.PerformanceService;
import jakarta.validation.constraints.Positive;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/performances")
public class PerformanceController {

	private final PerformanceService performanceService;

	public PerformanceController(PerformanceService performanceService) {
		this.performanceService = performanceService;
	}

	/**
	 * {@code @Positive}는 Spring MVC의 내장 메서드 검증으로 확인되고, 실패하면
	 * HandlerMethodValidationException이 난다. 클래스에 {@code @Validated}를 붙이면 AOP 방식으로 바뀌어
	 * 다른 예외(ConstraintViolationException)가 나므로 붙이지 않는다.
	 */
	@GetMapping("/{performanceId}")
	public PerformanceResponse getPerformance(
			@PathVariable @Positive(message = "공연 ID는 1 이상이어야 합니다.") Long performanceId) {
		return performanceService.getPerformance(performanceId);
	}

}
