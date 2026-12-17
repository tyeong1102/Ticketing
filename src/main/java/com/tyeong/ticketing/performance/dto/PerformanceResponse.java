package com.tyeong.ticketing.performance.dto;

import com.tyeong.ticketing.performance.domain.Performance;

/**
 * 공연 단건 조회 응답 (스펙 001 4장). 엔티티를 그대로 내보내지 않고, createdAt·updatedAt은 넣지 않는다.
 */
public record PerformanceResponse(
		Long id,
		String title,
		String description,
		int runningTimeMinutes
) {

	public static PerformanceResponse from(Performance performance) {
		return new PerformanceResponse(
				performance.getId(),
				performance.getTitle(),
				performance.getDescription(),
				performance.getRunningTimeMinutes()
		);
	}

}
