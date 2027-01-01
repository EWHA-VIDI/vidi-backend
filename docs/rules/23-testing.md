# 테스트

담당자: 김미리

## 규칙

- 테스트는 `src/test/kotlin`에서 대상 클래스와 같은 패키지에 `<대상>Test`로 둔다.
- 테스트는 JUnit5 `@Test`로 쓰고 검증은 Kotest matcher(`shouldBe`, `shouldNotBeNull`)를 쓴다.
- 테스트 이름은 백틱 안에 한국어 문장으로 "조건 + 기대 결과"를 쓴다.
- 단위 테스트는 Spring 없이 대상 객체를 직접 만들고, 의존 객체는 MockK(`mockk`, `every`, `verify`)로 대신한다.
- Repository 테스트는 `com.vidi.support.RepositoryTest`를 붙인다. 실제 MySQL에 Flyway를 적용하고 `ddl-auto=validate`로 띄운 뒤 테스트마다 롤백한다.
- Repository 테스트에서 저장 결과를 확인할 때는 `saveAndFlush` 후 `EntityManager.clear()`를 하고 다시 조회한다. 1차 캐시가 아니라 DB 값을 확인하기 위해서다.
- 현재 시각에 따라 결과가 바뀌는 코드는 `Clock`을 주입받고, 테스트에서는 `com.vidi.support.MutableClock`으로 시각을 고정한다.
- 테스트용 DB는 로컬은 `docker compose up -d --wait`로 띄운 MySQL, CI는 워크플로의 MySQL 서비스를 쓴다.
- Testcontainers는 쓰지 않는다. 로컬과 CI 모두 같은 MySQL 8.4를 이미 띄우고, 테스트를 롤백해 데이터가 남지 않기 때문이다. 테스트끼리 데이터가 섞이는 문제가 생기면 다시 정한다.
- PR 전에 `./gradlew build`로 테스트와 정적 검사를 함께 통과시킨다.

## 하지 않는 것

- H2 같은 다른 DB로 바꿔 테스트를 통과시키지 않는다.
- 테스트에서 `Instant.now()`나 `Thread.sleep`으로 시각 차이를 만들지 않는다.
- 롤백하지 않는 테스트로 로컬 DB에 데이터를 남기지 않는다.
- 실행 순서에 기대는 테스트를 만들지 않는다.
- 실패하는 테스트를 `@Disabled`로 끄고 머지하지 않는다.

## 예시

단위 테스트 (MockK):

```kotlin
class JpaAuditingConfigTest {
    @Test
    fun `Auditing 시각은 주입한 Clock의 현재 시각을 쓴다`() {
        val now = Instant.parse("2026-12-20T00:00:00Z")
        val clock = mockk<Clock> { every { instant() } returns now }

        JpaAuditingConfig().auditingDateTimeProvider(clock).now shouldBe Optional.of(now)
    }
}
```

Repository 테스트:

```kotlin
@RepositoryTest
class MemberRepositoryTest
    @Autowired
    constructor(
        private val memberRepository: MemberRepository,
        private val entityManager: EntityManager,
        private val clock: MutableClock,
    ) {
        @Test
        fun `변경해서 저장하면 수정 시각만 바뀐다`() {
            clock.now = CREATED
            val saved = memberRepository.saveAndFlush(member())

            clock.now = UPDATED
            saved.recordLogin(UPDATED)
            memberRepository.saveAndFlush(saved)
            entityManager.clear()

            val found = memberRepository.findByIdOrNull(saved.id).shouldNotBeNull()
            found.createdAt shouldBe CREATED
            found.updatedAt shouldBe UPDATED
        }
    }
```
