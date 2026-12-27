package com.tyeong.ticketing.hold.domain;

import com.tyeong.ticketing.common.entity.BaseTimeEntity;
import com.tyeong.ticketing.schedule.domain.ScheduleSeat;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** 선점·해제 이력 (ADR 005). 추가만 하고 수정하지 않는다. */
@Entity
@Table(name = "seat_hold_history")
public class SeatHoldHistory extends BaseTimeEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "schedule_seat_id", nullable = false, updatable = false)
	private ScheduleSeat scheduleSeat;

	@Column(name = "user_id", nullable = false, updatable = false)
	private Long userId;

	/** Hibernate는 MySQL에서 enum을 ENUM 타입으로 다루므로, 컬럼 타입(VARCHAR)을 직접 지정한다. */
	@Enumerated(EnumType.STRING)
	@JdbcTypeCode(SqlTypes.VARCHAR)
	@Column(nullable = false, updatable = false, length = 10)
	private HoldAction action;

	/** 해제 기록에는 없다. */
	@Column(name = "expires_at", updatable = false)
	private LocalDateTime expiresAt;

	/** JPA 전용 */
	protected SeatHoldHistory() {
	}

	private SeatHoldHistory(ScheduleSeat scheduleSeat, Long userId, HoldAction action, LocalDateTime expiresAt) {
		this.scheduleSeat = scheduleSeat;
		this.userId = userId;
		this.action = action;
		this.expiresAt = expiresAt;
	}

	public static SeatHoldHistory held(ScheduleSeat scheduleSeat, Long userId, LocalDateTime expiresAt) {
		return new SeatHoldHistory(scheduleSeat, userId, HoldAction.HELD, expiresAt);
	}

	public static SeatHoldHistory released(ScheduleSeat scheduleSeat, Long userId) {
		return new SeatHoldHistory(scheduleSeat, userId, HoldAction.RELEASED, null);
	}

}
