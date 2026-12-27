package com.tyeong.ticketing.hold.exception;

import com.tyeong.ticketing.common.exception.ConflictException;

public class SeatAlreadyHeldException extends ConflictException {

	public SeatAlreadyHeldException() {
		super("이미 선점된 좌석이 있습니다.");
	}

}
