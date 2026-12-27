package com.tyeong.ticketing.schedule.exception;

import com.tyeong.ticketing.common.exception.NotFoundException;

public class ScheduleNotFoundException extends NotFoundException {

	public ScheduleNotFoundException(Long scheduleId) {
		super("회차를 찾을 수 없습니다. id=" + scheduleId);
	}

}
