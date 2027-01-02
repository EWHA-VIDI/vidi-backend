package com.vidi.global.config

import org.springframework.beans.factory.annotation.Value
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import software.amazon.awssdk.regions.Region
import software.amazon.awssdk.services.s3.S3Client

@Configuration
class SignupStorageConfig {
    @Bean
    @ConditionalOnMissingBean(S3Client::class)
    fun signupS3Client(
        @Value("\${vidi.signup.region:ap-northeast-2}") region: String,
    ): S3Client = S3Client.builder().region(Region.of(region)).build()
}
