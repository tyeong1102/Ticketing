package com.tyeong.ticketing.performance.exception;

public class PerformanceNotFoundException extends RuntimeException {

	public PerformanceNotFoundException(Long performanceId) {
		super("공연을 찾을 수 없습니다. id=" + performanceId);
	}

}
