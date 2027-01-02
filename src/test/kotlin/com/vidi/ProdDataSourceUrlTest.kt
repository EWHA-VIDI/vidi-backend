package com.vidi

import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test
import org.springframework.boot.env.YamlPropertySourceLoader
import org.springframework.core.io.ClassPathResource

// ProdOpenApiAccessTests는 DB 접속 주소를 덮어쓰므로 운영 URL은 여기서 파일 값으로 확인한다.
class ProdDataSourceUrlTest {
    @Test
    fun `운영 DB 주소는 RDS 인증서를 검증하고 UTC 세션으로 접속한다`() {
        val source =
            YamlPropertySourceLoader()
                .load("prod", ClassPathResource("application-prod.yml"))
                .single()

        source.getProperty("spring.datasource.url").toString() shouldBe
            "jdbc:mysql://\${DB_HOST}:3306/vidi" +
            "?sslMode=VERIFY_IDENTITY&connectionTimeZone=UTC&forceConnectionTimeZoneToSession=true"
    }
}
