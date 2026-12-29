# 패키지 구조

담당자: 김미리

## 규칙

- 최상위 패키지는 `com.vidi`이고 그 아래를 `domain`과 `global`로 나눈다.
- `domain/<도메인>` 아래에 `controller`, `service`, `repository`, `entity`, `dto`를 둔다. 아직 파일이 없는 폴더는 `.gitkeep`으로 남긴다.
- `global`에는 여러 도메인이 함께 쓰는 코드를 둔다. 예: 설정(`config`), 공통 Entity(`entity`), 에러(`error`), 응답(`response`)
- 도메인은 ERD의 테이블 묶음 기준으로 나눈다.

| 도메인 | 테이블 |
| --- | --- |
| `member` | member, member_application |
| `product` | category, topic, product, product_alias |
| `youtube` | channel_account, video, comment |
| `analysis` | analysis_run, suspect_cluster, cluster_member, cluster_signal, product_mention, evidence_view_log |
| `review` | candidate_review |
| `investigation` | candidate_investigation |

- 조회 서비스는 `XxxQueryService`, 변경 서비스는 `XxxCommandService`로 나눈다. 트랜잭션 적용 방법은 [트랜잭션 및 로깅](13-transaction-logging.md)을 따른다.
- 다른 도메인 서비스를 쓰는 방법은 다른 도메인에 무엇을 하느냐로 나눈다.
  - **읽기만 할 때**: 자기 도메인 서비스가 그 도메인의 QueryService를 주입받는다. Facade를 만들지 않는다. 예: 조사 결과를 저장하면서 후보가 전달된 상태인지 `ReviewQueryService`로 확인
  - **두 개 이상 도메인을 바꿀 때**: `XxxFacade`를 만들어 각 도메인의 CommandService를 한 트랜잭션으로 차례로 부른다. 예: 1차 검토 결과를 저장하고(`review`) 탐지 후보의 검토 상태도 바꾸는(`analysis`) 경우
- Facade는 바꾸는 도메인 중 주가 되는 도메인의 `service` 패키지에 둔다.
- 같은 도메인 안의 Entity끼리는 `@ManyToOne(fetch = FetchType.LAZY)`로 연관관계를 맺는다.
- 다른 도메인의 Entity는 연관관계 대신 ID 값(`topicId`, `productId` 등)으로 참조한다.
- 클래스 이름은 역할을 접미사로 붙인다: `Controller`, `QueryService`, `CommandService`, `Facade`, `Repository`, `Request`, `Response`.
- Entity와 enum은 접미사 없이 도메인 용어로 이름 짓는다 (`Member`, `MemberStatus`).

## 하지 않는 것

- 다른 도메인의 Repository를 직접 주입받지 않는다.
- 다른 도메인의 Entity와 `@ManyToOne`, `@OneToMany` 연관관계를 맺지 않는다.
- Controller에서 Repository를 직접 부르지 않는다.
- Facade가 다른 Facade를 부르지 않는다.
- 도메인 하나에서만 쓰는 코드를 `global`에 두지 않는다.
- `util`, `common`, `helper` 같은 이름의 패키지를 만들지 않는다.

## 예시

```text
com.vidi
├── domain
│   ├── member
│   │   ├── controller
│   │   ├── dto
│   │   ├── entity        Member, MemberApplication, MemberRole, MemberStatus
│   │   ├── repository    MemberRepository, MemberApplicationRepository
│   │   └── service
│   └── youtube
│       ├── entity        ChannelAccount, Video, Comment
│       └── ...
└── global
    ├── config            ClockConfig, JpaAuditingConfig
    └── entity            BaseCreatedEntity, BaseTimeEntity
```

같은 도메인은 연관관계, 다른 도메인은 ID로 참조한다.

```kotlin
// youtube 도메인 안: Comment -> Video
@ManyToOne(fetch = FetchType.LAZY, optional = false)
@JoinColumn(name = "video_id", nullable = false)
var video: Video = video
    protected set

// youtube -> product 도메인: ID만 둔다
@Column(name = "topic_id", nullable = false)
var topicId: Long = topicId
    protected set
```
