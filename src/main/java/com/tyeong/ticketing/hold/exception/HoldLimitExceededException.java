package com.tyeong.ticketing.hold.exception;

import com.tyeong.ticketing.common.exception.ConflictException;

public class HoldLimitExceededException extends ConflictException {

	public HoldLimitExceededException(int maxSeats) {
		super("한 회차에서 최대 " + maxSeats + "석까지 선점할 수 있습니다.");
	}

}
