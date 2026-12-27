package com.tyeong.ticketing.hold.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.List;
import org.hibernate.validator.constraints.UniqueElements;

/** 좌석 선점 요청 (스펙 003) */
public record HoldRequest(
		@NotNull(message = "좌석을 선택해야 합니다.")
		@Size(min = 1, max = MAX_SEATS, message = "좌석은 {min}~{max}개 선택할 수 있습니다.")
		@UniqueElements(message = "같은 좌석을 두 번 선택할 수 없습니다.")
		List<@NotNull(message = "좌석 ID가 비어 있습니다.")
				@Positive(message = "좌석 ID는 1 이상이어야 합니다.") Long> scheduleSeatIds) {

	/** 한 사용자가 한 회차에서 가질 수 있는 최대 좌석 수. 요청 검증과 선점 로직이 함께 쓴다. */
	public static final int MAX_SEATS = 2;

}
