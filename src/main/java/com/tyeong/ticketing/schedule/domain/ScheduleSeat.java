package com.tyeong.ticketing.schedule.domain;

import com.tyeong.ticketing.common.entity.BaseTimeEntity;
import com.tyeong.ticketing.venue.domain.Seat;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/** 회차좌석: 특정 회차의 좌석과 가격. 선점·예매의 대상이 된다. */
@Entity
@Table(name = "schedule_seat")
public class ScheduleSeat extends BaseTimeEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "schedule_id", nullable = false)
	private Schedule schedule;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "seat_id", nullable = false)
	private Seat seat;

	/** 원 단위 */
	@Column(nullable = false)
	private int price;

	/** JPA 전용 */
	protected ScheduleSeat() {
	}

	public Long getId() {
		return id;
	}

	public Schedule getSchedule() {
		return schedule;
	}

	public Seat getSeat() {
		return seat;
	}

	public int getPrice() {
		return price;
	}

}
