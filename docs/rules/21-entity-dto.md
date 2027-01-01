# Entity와 DTO

담당자: 김미리

## 규칙

- Entity는 일반 `class`로 만들고 생성자 파라미터를 받아 본문의 `var` 프로퍼티에 넣는다.
- Entity의 프로퍼티는 `protected set`으로 두고, 값 변경은 의미가 드러나는 메서드(`recordLogin`, `approve`)로만 한다.
- ID는 `var id: Long = 0L` + `@GeneratedValue(strategy = GenerationType.IDENTITY)`로 둔다. 유튜브 ID처럼 외부에서 정해진 문자열 ID는 생성자로 받는다.
- 생성·수정 시각이 있는 테이블은 `BaseTimeEntity`, 생성 시각만 있는 테이블은 `BaseCreatedEntity`를 상속한다.
- 수집 시각(`collected_at`)처럼 데이터 파이프라인이 정하는 시각은 Auditing을 쓰지 않고 일반 프로퍼티로 둔다.
- 시각은 `Instant`로 다루고 `@JdbcTypeCode(SqlTypes.TIMESTAMP)`를 붙여 DATETIME(6)에 매핑한다.
- enum 컬럼은 `@Enumerated(EnumType.STRING)`과 `@JdbcTypeCode(SqlTypes.VARCHAR)`를 함께 붙인다. MySQL에서 Hibernate가 ENUM 타입을 기대해 스키마 검증이 실패하는 것을 막는다.
- TEXT 컬럼은 `@Column(columnDefinition = "TEXT")`로 매핑한다.
- `@Column`의 `name`, `nullable`, `length`, `precision`, `scale`은 마이그레이션 SQL과 같게 적는다.
- 응답 DTO는 `data class XxxResponse`로 만들고, Entity에서 바꾸는 함수는 DTO의 `companion object`에 `from`으로 둔다. 별도 converter 패키지나 Entity 확장 함수 `toResponse()`는 쓰지 않는다.
- 요청 DTO는 `data class XxxRequest`로 만들고 검증 어노테이션은 `@field:`로 붙인다.
- 생성 시점에 정해진 초기값이 있는 상태(가입 직후 PENDING 등)는 생성자로 받지 않고 프로퍼티 초기값으로 둔다.
- 생성자 파라미터가 7개 이상이면 Detekt LongParameterList에 걸린다. 수집 데이터처럼 컬럼을 그대로 받아야 하는 Entity만 클래스에 `@Suppress("LongParameterList")`를 붙이고 KDoc에 이유를 적는다.
- 의존성은 생성자 주입으로 받는다.
- 단건 조회는 `findByIdOrNull(id) ?: throw BusinessException(ErrorCode.NOT_FOUND)`로 없을 때를 처리한다.

## 하지 않는 것

- Entity를 `data class`로 만들지 않는다. equals, hashCode, toString이 지연 로딩 프록시와 연관관계를 건드린다.
- Entity에 public setter를 열지 않는다.
- Entity를 Controller 응답으로 그대로 내보내지 않는다.
- `@OneToMany` 양방향 연관관계를 필요해지기 전에 미리 만들지 않는다.
- `@Autowired` 필드 주입이나 `lateinit` 필드 주입을 쓰지 않는다.
- `findById(id).get()`이나 `!!`로 없는 경우를 넘기지 않는다.

## 예시

```kotlin
@Entity
@Table(name = "member")
class Member(
    loginId: String,
    password: String,
    name: String,
    email: String,
    organization: String?,
    role: MemberRole = MemberRole.INVESTIGATOR,
) : BaseTimeEntity() {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "member_id")
    var id: Long = 0L
        protected set

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "status", nullable = false, length = 20)
    var status: MemberStatus = MemberStatus.PENDING
        protected set

    // ...

    fun recordLogin(at: Instant) {
        lastLoginAt = at
    }
}
```

```kotlin
data class MemberResponse(
    val id: Long,
    val name: String,
    val status: MemberStatus,
) {
    companion object {
        fun from(member: Member) = MemberResponse(member.id, member.name, member.status)
    }
}
```
