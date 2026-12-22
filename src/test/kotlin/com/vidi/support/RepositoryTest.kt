package com.vidi.support

import org.springframework.boot.test.context.SpringBootTest
import org.springframework.context.annotation.Import
import org.springframework.test.context.TestExecutionListeners
import org.springframework.test.context.TestExecutionListeners.MergeMode
import org.springframework.transaction.annotation.Transactional

/**
 * Repository 테스트용 어노테이션.
 *
 * - 로컬은 docker compose의 MySQL, CI는 워크플로의 MySQL 서비스에 Flyway를 적용하고 ddl-auto=validate로 띄운다.
 * - 테스트마다 트랜잭션을 롤백하므로 로컬 DB에 테스트 데이터가 남지 않는다.
 * - 현재 시각은 [MutableClock]으로 바꿀 수 있고, 테스트 메서드마다 초기 시각으로 되돌린다.
 */
@Target(AnnotationTarget.CLASS)
@Retention(AnnotationRetention.RUNTIME)
@SpringBootTest
@Transactional
@Import(TestClockConfig::class)
@TestExecutionListeners(
    listeners = [MutableClockResetListener::class],
    mergeMode = MergeMode.MERGE_WITH_DEFAULTS,
)
annotation class RepositoryTest
