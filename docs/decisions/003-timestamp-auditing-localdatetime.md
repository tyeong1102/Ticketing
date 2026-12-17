# 003. 생성·수정 시각은 JPA Auditing + LocalDateTime(Asia/Seoul)으로 기록한다

- 상태: 결정됨
- 날짜: 2026-12-14
- 관련 스펙: [001 공연 단건 조회](../specs/001-performance-query.md)

## 문제

모든 엔티티에 들어갈 `created_at`, `updated_at`을 누가 채울지, 그리고 Java에서 어떤 시간 타입으로 다룰지 정해야 한다.

## 원인 (왜 지금 정해야 하나)

- 첫 엔티티(Performance)부터 두 컬럼이 들어간다. 여기서 정한 방식을 이후 모든 엔티티가 따른다.
- CLAUDE.md 규칙상 시간은 `Clock`을 주입받아 써야 한다. 선점 만료(5분) 테스트를 `sleep` 없이 하기 위해서다. 생성·수정 시각도 같은 `Clock`을 따라야 시간 기준이 하나로 유지된다.
- 배포 서버는 보통 UTC로 돌아서 시간대 처리를 정하지 않으면 9시간 차이가 생길 수 있다.

## 선택지 비교

### 1) 누가 채우나

| | JPA Auditing | `@PrePersist` | DB 기본값 (`DEFAULT CURRENT_TIMESTAMP(6)`) |
|---|---|---|---|
| `Clock` 사용 | `DateTimeProvider` 빈이 주입받은 `Clock`을 씀 | 엔티티는 빈이 아니어서 주입 불가. static 우회 필요 | 불가. DB 서버 시각을 씀 |
| 재사용 | 공통 부모 엔티티에 한 번 정의 | 엔티티마다 또는 부모 엔티티에 | 테이블마다 SQL에 정의 |
| 설정 | 설정 클래스 + `DateTimeProvider` 빈 | 없음 | 없음 |
| 테스트에서 시간 고정 | 가능 | 어려움 | 어려움 |

### 2) Java 시간 타입

| | `LocalDateTime` | `Instant` |
|---|---|---|
| 의미 | 시간대 없는 벽시계 시각 | 시간대와 무관한 한 시점 (UTC로 표시) |
| DB 직접 조회 | 한국 시각 그대로 보임 | UTC로 보여 +9시간 계산 필요 |
| 시간대 실수 | `Clock` 없이 `now()`를 쓰면 서버 시간대(UTC)로 저장되어 섞임 | 생기지 않음 |
| 해외 확장 | UTC로 옮기는 마이그레이션 필요 | 그대로 사용 |
| 국내 자료 | 많음 | 상대적으로 적음 |

## 선택

**JPA Auditing + `LocalDateTime`, 기준 시간대 `Asia/Seoul`.**

- 공통 부모 엔티티(`@MappedSuperclass`)에 `@CreatedDate`, `@LastModifiedDate`를 둔다.
- `DateTimeProvider` 빈이 주입받은 `Clock`으로 현재 시각을 만든다.
- DB 컬럼은 `DATETIME(6)`.

## 함께 지킬 규칙

1. `Clock` 빈은 `Clock.system(ZoneId.of("Asia/Seoul"))`로 만든다. `systemDefaultZone()`은 쓰지 않는다.
2. `LocalDateTime.now()`를 인자 없이 호출하지 않는다. 항상 `now(clock)`.
3. JDBC URL의 `serverTimezone=Asia/Seoul`을 유지한다. Hibernate 쪽 시간대 설정이 따로 필요한지는 구현 시 확인한다.
4. `@EnableJpaAuditing`은 메인 클래스가 아니라 별도 `@Configuration`에 둔다. 메인 클래스에 두면 `@WebMvcTest` 같은 슬라이스 테스트가 깨질 수 있다. (Boot 4에서의 동작은 구현 시 확인)
5. `created_at`/`updated_at`은 기록용이다. 선점 만료 시각 같은 **도메인 시간은 Service가 `Clock`으로 직접 계산**하고 auditing에 맡기지 않는다.
6. JPQL 벌크 업데이트는 auditing을 거치지 않아 `updated_at`이 갱신되지 않는다. 벌크 업데이트를 도입할 때(예: 만료 선점 일괄 해제) 다시 검토한다.

## 버린 대안과 이유

- **`@PrePersist`**: 엔티티에 `Clock`을 주입할 수 없어 시간 규칙을 지키기 어렵다.
- **DB 기본값**: 앱의 `Clock`과 시간 기준이 갈라지고, 테스트에서 시간을 고정할 수 없다.
- **`Instant`**: 시간대 실수에 더 안전하지만, DB를 직접 조회할 때마다 UTC를 변환해야 한다. 2·3단계에서 결과를 DB에서 직접 세어 확인할 일이 많아 가독성을 우선했다.

## 감수한 점

- 한국 외 시간대로 확장하면 시간 컬럼을 UTC 기준으로 옮기는 마이그레이션이 필요하다.
- 규칙 2를 사람이 지켜야 한다. 지금은 코드 리뷰로 확인하고, CI 도입 시 자동 검사(예: ArchUnit)를 검토한다.

## 참고

- 2단계 회차(Schedule)의 공연 시작 시각은 "현지 기준 약속 시각"이라 기록용 시각과 성격이 다르다. 그때 따로 판단한다.

## 결과

(도입 후 기록)
