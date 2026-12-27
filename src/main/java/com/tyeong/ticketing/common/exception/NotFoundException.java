package com.tyeong.ticketing.common.exception;

/**
 * 요청한 자원이 없을 때 던지는 예외의 부모. {@link GlobalExceptionHandler}가 404로 바꾼다.
 * 메시지가 응답의 detail로 나가므로 내부 정보를 넣지 않는다.
 */
public abstract class NotFoundException extends RuntimeException {

	protected NotFoundException(String message) {
		super(message);
	}

}
