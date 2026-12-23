package com.tyeong.ticketing.schedule.domain;

import com.tyeong.ticketing.common.entity.BaseTimeEntity;
import com.tyeong.ticketing.performance.domain.Performance;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

/** 회차: 공연의 특정 일시 */
@Entity
@Table(name = "schedule")
public class Schedule extends BaseTimeEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "performance_id", nullable = false)
	private Performance performance;

	/** 공연장 현지 시각 */
	@Column(name = "starts_at", nullable = false)
	private LocalDateTime startsAt;

	/** JPA 전용 */
	protected Schedule() {
	}

	public Long getId() {
		return id;
	}

	public Performance getPerformance() {
		return performance;
	}

	public LocalDateTime getStartsAt() {
		return startsAt;
	}

}
