package com.tyeong.ticketing.hold.exception;

import com.tyeong.ticketing.common.exception.ConflictException;

public class ScheduleAlreadyStartedException extends ConflictException {

	public ScheduleAlreadyStartedException(Long scheduleId) {
		super("이미 시작한 회차입니다. id=" + scheduleId);
	}

}
