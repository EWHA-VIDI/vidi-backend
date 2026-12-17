package com.vidi.global.config

import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.data.auditing.DateTimeProvider
import org.springframework.data.jpa.repository.config.EnableJpaAuditing
import java.time.Clock
import java.util.Optional

/**
 * JPA Auditing 설정.
 *
 * 메인 클래스에 두면 슬라이스 테스트(@WebMvcTest 등)에서 JPA 설정을 요구하므로 별도 클래스로 분리한다.
 * 실행 환경의 시간대와 상관없이 같은 시각이 기록되도록 [Clock]의 Instant(UTC)를 사용한다.
 */
@Configuration(proxyBeanMethods = false)
@EnableJpaAuditing(dateTimeProviderRef = "auditingDateTimeProvider")
class JpaAuditingConfig {
    @Bean
    fun auditingDateTimeProvider(clock: Clock): DateTimeProvider = DateTimeProvider { Optional.of(clock.instant()) }
}
