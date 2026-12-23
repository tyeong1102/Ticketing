package com.tyeong.ticketing.venue.domain;

import com.tyeong.ticketing.common.entity.BaseTimeEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/** 공연장의 물리적 좌석. 판매 상태는 회차마다 다르므로 여기에 두지 않는다. */
@Entity
@Table(name = "seat")
public class Seat extends BaseTimeEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "venue_id", nullable = false)
	private Venue venue;

	@Column(nullable = false, length = 20)
	private String section;

	@Column(name = "row_label", nullable = false, length = 10)
	private String rowLabel;

	@Column(name = "seat_number", nullable = false)
	private int seatNumber;

	/** JPA 전용 */
	protected Seat() {
	}

	public Long getId() {
		return id;
	}

	public Venue getVenue() {
		return venue;
	}

	public String getSection() {
		return section;
	}

	public String getRowLabel() {
		return rowLabel;
	}

	public int getSeatNumber() {
		return seatNumber;
	}

}
