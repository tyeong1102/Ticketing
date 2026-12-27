package com.tyeong.ticketing.hold.dto;

import java.time.LocalDateTime;
import java.util.List;

/** 좌석 선점 응답 (스펙 003) */
public record HoldResponse(Long scheduleId, List<Long> scheduleSeatIds, LocalDateTime expiresAt) {
}
