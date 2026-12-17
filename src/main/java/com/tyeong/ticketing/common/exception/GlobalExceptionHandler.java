package com.tyeong.ticketing.common.exception;

import com.tyeong.ticketing.performance.exception.PerformanceNotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.TypeMismatchException;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * 모든 오류 응답을 ProblemDetail(RFC 9457)로 통일한다.
 * <p>
 * {@link ResponseEntityExceptionHandler}를 상속해서 Spring MVC가 던지는 예외(타입 변환 실패, 검증 실패,
 * 없는 경로 등)는 기본적으로 ProblemDetail로 바뀐다. 스펙 001이 정한 문구가 필요한 것만 덮어쓴다.
 */
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

	private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

	/** 404: 없는 공연 */
	@ExceptionHandler(PerformanceNotFoundException.class)
	public ProblemDetail handlePerformanceNotFound(PerformanceNotFoundException ex) {
		return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
	}

	/** 400: 타입 변환 실패 (예: /api/performances/abc, Long 범위 초과) */
	@Override
	protected ResponseEntity<Object> handleTypeMismatch(TypeMismatchException ex, HttpHeaders headers,
			HttpStatusCode status, WebRequest request) {
		ProblemDetail body = ProblemDetail.forStatusAndDetail(status, "잘못된 요청 형식입니다.");
		return handleExceptionInternal(ex, body, headers, status, request);
	}

	/** 400: @PathVariable 등 메서드 파라미터 검증 실패 (예: @Positive 위반). 문구는 제약 어노테이션의 message를 쓴다. */
	@Override
	protected ResponseEntity<Object> handleHandlerMethodValidationException(HandlerMethodValidationException ex,
			HttpHeaders headers, HttpStatusCode status, WebRequest request) {
		String detail = ex.getAllErrors().stream()
				.map(MessageSourceResolvable::getDefaultMessage)
				.findFirst()
				.orElse("잘못된 요청입니다.");
		ProblemDetail body = ProblemDetail.forStatusAndDetail(status, detail);
		return handleExceptionInternal(ex, body, headers, status, request);
	}

	/**
	 * 500: 예상하지 못한 예외 (T5).
	 * 예외 메시지에는 SQL·테이블 이름이 들어 있을 수 있으므로 응답에는 고정 문구만 넣고, 원인은 서버 로그에만 남긴다.
	 */
	@ExceptionHandler(Exception.class)
	public ProblemDetail handleUnexpected(Exception ex) {
		log.error("처리하지 못한 예외", ex);
		return ProblemDetail.forStatusAndDetail(HttpStatus.INTERNAL_SERVER_ERROR, "서버 내부 오류가 발생했습니다.");
	}

}
