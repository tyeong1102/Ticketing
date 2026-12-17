package com.tyeong.ticketing.common.config;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Optional;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.auditing.DateTimeProvider;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

/**
 * created_at·updated_at을 채우는 JPA Auditing 설정 (ADR 003).
 * <p>
 * 메인 클래스가 아니라 여기에 둔다. {@code @WebMvcTest}는 웹 계층 빈만 만들기 때문에 이 설정을 읽지 않고,
 * 그래서 JPA 없이도 웹 계층 테스트가 뜬다 (ADR 003 규칙 4).
 */
@Configuration(proxyBeanMethods = false)
@EnableJpaAuditing(dateTimeProviderRef = "auditingDateTimeProvider")
public class JpaAuditingConfig {

	/** Auditing도 앱과 같은 {@link Clock}을 쓴다. 기본값은 시스템 시계라 Clock 규칙을 벗어난다. */
	@Bean
	public DateTimeProvider auditingDateTimeProvider(Clock clock) {
		return () -> Optional.of(LocalDateTime.now(clock));
	}

}
