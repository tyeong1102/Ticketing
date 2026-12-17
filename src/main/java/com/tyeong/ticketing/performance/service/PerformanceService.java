package com.tyeong.ticketing.performance.service;

import com.tyeong.ticketing.performance.dto.PerformanceResponse;
import com.tyeong.ticketing.performance.exception.PerformanceNotFoundException;
import com.tyeong.ticketing.performance.repository.PerformanceRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PerformanceService {

	private final PerformanceRepository performanceRepository;

	public PerformanceService(PerformanceRepository performanceRepository) {
		this.performanceRepository = performanceRepository;
	}

	/**
	 * 읽기 전용 트랜잭션. 엔티티 → DTO 변환까지 트랜잭션 안에서 끝내서,
	 * open-in-view=false여도 Controller에서 지연 로딩 예외가 나지 않게 한다.
	 */
	@Transactional(readOnly = true)
	public PerformanceResponse getPerformance(Long performanceId) {
		return performanceRepository.findById(performanceId)
				.map(PerformanceResponse::from)
				.orElseThrow(() -> new PerformanceNotFoundException(performanceId));
	}

}
