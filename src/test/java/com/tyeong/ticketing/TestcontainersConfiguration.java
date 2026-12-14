package com.tyeong.ticketing;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.testcontainers.mysql.MySQLContainer;
import org.testcontainers.utility.DockerImageName;

/**
 * DB 테스트용 MySQL 8.4 컨테이너 (ADR 002).
 * <p>
 * {@code @Import(TestcontainersConfiguration.class)}를 붙인 테스트는 이 컨테이너에 접속한다.
 * {@code @ServiceConnection}이 컨테이너의 URL·계정을 DataSource 설정으로 넣어 주므로
 * {@code .env}나 {@code spring.datasource.*} 설정이 필요 없다.
 * 같은 설정을 쓰는 테스트들은 스프링 테스트 컨텍스트 캐시로 컨테이너 하나를 공유한다.
 */
@TestConfiguration(proxyBeanMethods = false)
public class TestcontainersConfiguration {

	@Bean
	@ServiceConnection
	MySQLContainer mysqlContainer() {
		// compose.yaml과 같은 태그. latest 금지.
		return new MySQLContainer(DockerImageName.parse("mysql:8.4"));
	}

}
