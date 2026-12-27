package com.tyeong.ticketing.hold.controller;

import com.tyeong.ticketing.hold.dto.HoldRequest;
import com.tyeong.ticketing.hold.dto.HoldResponse;
import com.tyeong.ticketing.hold.service.HoldService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** X-User-Id 헤더는 로그인 도입 전까지의 임시 방식이다 (스펙 003). */
@RestController
@RequestMapping("/api/schedules/{scheduleId}/holds")
public class HoldController {

	private static final String USER_ID_HEADER = "X-User-Id";

	private final HoldService holdService;

	public HoldController(HoldService holdService) {
		this.holdService = holdService;
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public HoldResponse hold(
			@RequestHeader(USER_ID_HEADER) @Positive(message = "사용자 ID는 1 이상이어야 합니다.") Long userId,
			@PathVariable @Positive(message = "회차 ID는 1 이상이어야 합니다.") Long scheduleId,
			@RequestBody @Valid HoldRequest request) {
		return holdService.hold(userId, scheduleId, request.scheduleSeatIds());
	}

	@DeleteMapping
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void release(
			@RequestHeader(USER_ID_HEADER) @Positive(message = "사용자 ID는 1 이상이어야 합니다.") Long userId,
			@PathVariable @Positive(message = "회차 ID는 1 이상이어야 합니다.") Long scheduleId) {
		holdService.release(userId, scheduleId);
	}

}
