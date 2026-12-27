package com.tyeong.ticketing.common.exception;

/**
 * 요청 형식은 맞지만 현재 상태와 충돌할 때 던지는 예외의 부모. {@link GlobalExceptionHandler}가 409로 바꾼다.
 * 메시지가 응답의 detail로 나가므로 내부 정보를 넣지 않는다.
 */
public abstract class ConflictException extends RuntimeException {

	protected ConflictException(String message) {
		super(message);
	}

}
