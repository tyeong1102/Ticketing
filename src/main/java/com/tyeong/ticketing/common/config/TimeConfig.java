package com.tyeong.ticketing.common.config;

import java.time.Clock;
import java.time.ZoneId;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 앱 전체가 쓰는 시계 (ADR 003 규칙 1).
 * <p>
 * 시간이 필요한 곳은 {@code LocalDateTime.now()} 대신 이 {@link Clock}을 주입받아 {@code now(clock)}을 쓴다.
 * 서버 시간대(UTC 등)와 상관없이 Asia/Seoul 기준이 되고, 테스트에서는 고정 시계로 바꿀 수 있다.
 */
@Configuration(proxyBeanMethods = false)
public class TimeConfig {

	public static final ZoneId ZONE = ZoneId.of("Asia/Seoul");

	@Bean
	public Clock clock() {
		return Clock.system(ZONE);
	}

}
