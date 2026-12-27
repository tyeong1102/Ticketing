package com.tyeong.ticketing.venue.domain;

import com.tyeong.ticketing.common.entity.BaseTimeEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** 공연장 */
@Entity
@Table(name = "venue")
public class Venue extends BaseTimeEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, length = 100)
	private String name;

	/** JPA 전용 */
	protected Venue() {
	}

	public Long getId() {
		return id;
	}

	public String getName() {
		return name;
	}

}
