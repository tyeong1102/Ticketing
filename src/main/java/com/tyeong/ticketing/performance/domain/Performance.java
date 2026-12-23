package com.tyeong.ticketing.performance.domain;

import com.tyeong.ticketing.common.entity.BaseTimeEntity;
import com.tyeong.ticketing.venue.domain.Venue;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/**
 * 공연 (스펙 001). 지금은 조회만 하므로 setter와 생성 메서드를 두지 않는다.
 */
@Entity
@Table(name = "performance")
public class Performance extends BaseTimeEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "venue_id", nullable = false)
	private Venue venue;

	@Column(nullable = false, length = 100)
	private String title;

	@Column(columnDefinition = "TEXT")
	private String description;

	@Column(name = "running_time_minutes", nullable = false)
	private int runningTimeMinutes;

	/** JPA 전용 */
	protected Performance() {
	}

	public Long getId() {
		return id;
	}

	public Venue getVenue() {
		return venue;
	}

	public String getTitle() {
		return title;
	}

	public String getDescription() {
		return description;
	}

	public int getRunningTimeMinutes() {
		return runningTimeMinutes;
	}

}
