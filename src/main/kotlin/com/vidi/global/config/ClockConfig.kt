package com.vidi.global.config

import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import java.time.Clock

/**
 * 현재 시각을 얻는 [Clock] 설정.
 *
 * 시각이 필요한 코드는 Instant.now()를 직접 부르지 않고 이 Bean을 주입받아 테스트에서 시각을 고정할 수 있게 한다.
 */
@Configuration(proxyBeanMethods = false)
class ClockConfig {
    @Bean
    fun clock(): Clock = Clock.systemUTC()
}
