package com.tyeong.ticketing.schedule.exception;

import com.tyeong.ticketing.common.exception.NotFoundException;

public class ScheduleSeatNotFoundException extends NotFoundException {

	public ScheduleSeatNotFoundException(Long scheduleId) {
		super("회차에 없는 좌석이 포함되어 있습니다. scheduleId=" + scheduleId);
	}

}
