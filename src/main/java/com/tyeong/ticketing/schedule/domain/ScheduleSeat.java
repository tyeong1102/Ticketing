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
import java.time.LocalDateTime;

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

	/** 선점한 사용자. 만료돼도 다음 선점 전까지 남아 있으므로 {@link #isHeldAt}으로 판단한다 (ADR 005). */
	@Column(name = "held_by")
	private Long heldBy;

	@Column(name = "hold_expires_at")
	private LocalDateTime holdExpiresAt;

	/** JPA 전용 */
	protected ScheduleSeat() {
	}

	/** 만료 시각과 같거나 지나면 선점이 아니다 (스펙 003 R2). */
	public boolean isHeldAt(LocalDateTime now) {
		return holdExpiresAt != null && now.isBefore(holdExpiresAt);
	}

	public void hold(Long userId, LocalDateTime expiresAt) {
		this.heldBy = userId;
		this.holdExpiresAt = expiresAt;
	}

	public void release() {
		this.heldBy = null;
		this.holdExpiresAt = null;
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
