package com.vidi.support

import org.springframework.test.context.TestContext
import org.springframework.test.context.support.AbstractTestExecutionListener

/**
 * 테스트 메서드마다 [MutableClock]을 초기 시각으로 되돌린다.
 *
 * Spring 컨텍스트는 테스트 클래스끼리 재사용되고, 바꾼 시각은 트랜잭션처럼 롤백되지 않는다.
 * 되돌리지 않으면 시각을 설정하지 않은 테스트가 앞 테스트가 남긴 시각을 쓰게 된다.
 */
class MutableClockResetListener : AbstractTestExecutionListener() {
    override fun beforeTestMethod(testContext: TestContext) {
        testContext.applicationContext
            .getBeanProvider(MutableClock::class.java)
            .ifAvailable { it.reset() }
    }
}
