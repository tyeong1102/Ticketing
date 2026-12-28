package com.tyeong.ticketing.common.exception;

import jakarta.servlet.http.HttpServletRequest;
import java.net.URI;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.TypeMismatchException;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * 모든 오류 응답을 ProblemDetail(RFC 9457)로 통일한다.
 * <p>
 * {@link ResponseEntityExceptionHandler}를 상속해서 Spring MVC가 던지는 예외(타입 변환 실패, 검증 실패,
 * 없는 경로 등)는 기본적으로 ProblemDetail로 바뀐다. 스펙 001이 정한 문구가 필요한 것만 덮어쓴다.
 * <p>
 * 모든 응답의 {@code instance}에는 요청 경로를 넣는다. Spring은 이 값을 자동으로 채우지 않는다.
 * 쿼리 스트링은 민감한 값이 담길 수 있어 넣지 않는다.
 */
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

	private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

	/** 404: 없는 자원 (공연, 회차 등) */
	@ExceptionHandler(NotFoundException.class)
	public ProblemDetail handleNotFound(NotFoundException ex, HttpServletRequest request) {
		return withInstance(ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage()), request);
	}

	/** 409: 현재 상태와 충돌 (이미 선점된 좌석 등) */
	@ExceptionHandler(ConflictException.class)
	public ProblemDetail handleConflict(ConflictException ex, HttpServletRequest request) {
		return withInstance(ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage()), request);
	}

	/**
	 * 503: 락 대기 시간 초과 또는 교착. 요청이 틀린 것이 아니라 지금 처리하지 못한 것이므로 다시 시도하면 된다.
	 * 좌석이 선점됐는지 확인하지 못한 상태라 409와 구분한다.
	 */
	@ExceptionHandler(PessimisticLockingFailureException.class)
	public ProblemDetail handleLockFailure(PessimisticLockingFailureException ex, HttpServletRequest request) {
		log.warn("락을 얻지 못함: {} {}", request.getMethod(), request.getRequestURI(), ex);
		return withInstance(ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE,
				"요청이 많아 처리하지 못했습니다. 잠시 후 다시 시도해 주세요."), request);
	}

	/** 400: 타입 변환 실패 (예: /api/performances/abc, Long 범위 초과) */
	@Override
	protected ResponseEntity<Object> handleTypeMismatch(TypeMismatchException ex, HttpHeaders headers,
			HttpStatusCode status, WebRequest request) {
		ProblemDetail body = ProblemDetail.forStatusAndDetail(status, "잘못된 요청 형식입니다.");
		return handleExceptionInternal(ex, body, headers, status, request);
	}

	/** 400: @PathVariable·@RequestHeader·@RequestBody 검증 실패 (예: @Positive 위반). 문구는 제약 어노테이션의 message를 쓴다. */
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
	public ProblemDetail handleUnexpected(Exception ex, HttpServletRequest request) {
		log.error("처리하지 못한 예외", ex);
		return withInstance(
				ProblemDetail.forStatusAndDetail(HttpStatus.INTERNAL_SERVER_ERROR, "서버 내부 오류가 발생했습니다."),
				request);
	}

	/**
	 * 부모 클래스가 처리하는 Spring MVC 예외(400 등)도 모두 여기를 거치므로, 한곳에서 instance를 채운다.
	 * 부모는 body가 null이면 안에서 ProblemDetail을 만들기 때문에, 부모 호출이 끝난 결과에 채운다.
	 */
	@Override
	protected ResponseEntity<Object> handleExceptionInternal(Exception ex, Object body, HttpHeaders headers,
			HttpStatusCode statusCode, WebRequest request) {
		ResponseEntity<Object> response = super.handleExceptionInternal(ex, body, headers, statusCode, request);
		if (response != null && response.getBody() instanceof ProblemDetail problemDetail
				&& request instanceof NativeWebRequest nativeRequest) {
			HttpServletRequest servletRequest = nativeRequest.getNativeRequest(HttpServletRequest.class);
			if (servletRequest != null) {
				withInstance(problemDetail, servletRequest);
			}
		}
		return response;
	}

	private static ProblemDetail withInstance(ProblemDetail problemDetail, HttpServletRequest request) {
		if (problemDetail.getInstance() != null) {
			return problemDetail;
		}
		try {
			problemDetail.setInstance(URI.create(request.getRequestURI()));
		}
		catch (IllegalArgumentException ignored) {
			// URI로 만들 수 없는 경로면 instance 없이 응답한다. 오류 응답을 만들다 또 실패하지 않게 하기 위해서다.
		}
		return problemDetail;
	}

}
