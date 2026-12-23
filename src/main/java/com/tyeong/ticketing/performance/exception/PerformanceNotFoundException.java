package com.tyeong.ticketing.performance.exception;

import com.tyeong.ticketing.common.exception.NotFoundException;

public class PerformanceNotFoundException extends NotFoundException {

	public PerformanceNotFoundException(Long performanceId) {
		super("공연을 찾을 수 없습니다. id=" + performanceId);
	}

}
