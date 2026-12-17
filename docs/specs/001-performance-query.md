# 001. 공연 단건 조회 API

- 상태: **확정** (2026-12-14) — Q1~Q5 결정 완료
- 다음 할 일: 테스트 T1~T5 리뷰(사용자, Claude가 작성) → 변경 파일 목록 확인 → 구현
- 개발 단계: 1단계 "로컬에서 API 하나가 DB까지 동작"

## 1. 목적

Controller → Service → Repository → MySQL까지 요청 한 번이 끝까지 통과하는 최소 경로를 만든다.
기능 자체보다 **이후 모든 기능이 따를 기본 골격**(계층 구조, 오류 응답 형식, 스키마 관리, DB 테스트 방식)을 정하는 것이 목적이다.

## 2. 범위

### 포함
- 공연(Performance) 테이블과 엔티티 1개
- 공연 단건 조회 API 1개
- 존재하지 않는 공연, 잘못된 ID에 대한 오류 응답
- 테스트 1개 이상 (실제 MySQL에서 DB까지 확인)

### 제외 (이후 단계)
- 공연 목록 조회, 검색, 페이징
- 공연장(Venue), 회차(Schedule), 좌석, 예매
- 공연 등록·수정·삭제 API (데이터는 마이그레이션 또는 테스트에서 직접 넣는다)
- 인증, 캐시

## 3. 데이터 모델

`performance` 테이블

| 컬럼 | 타입 | 제약 | 설명 |
|---|---|---|---|
| id | BIGINT | PK, AUTO_INCREMENT | |
| title | VARCHAR(100) | NOT NULL | 공연명 |
| description | TEXT | NULL 허용 | 공연 소개 |
| running_time_minutes | INT | NOT NULL, > 0 | 공연 시간(분) |
| created_at | DATETIME(6) | NOT NULL | 생성 시각 |
| updated_at | DATETIME(6) | NOT NULL | 수정 시각 |

- `running_time_minutes > 0`은 DB의 CHECK 제약으로도 막는다. (MySQL 8.0.16+에서 CHECK가 실제로 동작한다) 테스트 T4로 확인한다.
- 수정 API는 범위 밖이라 지금은 `updated_at`이 바뀌지 않지만, 모든 엔티티가 공통 부모 엔티티를 쓰므로 유지한다.
- `created_at`, `updated_at`은 JPA Auditing이 주입된 `Clock`(Asia/Seoul) 기준 `LocalDateTime`으로 채운다. ([ADR 003](../decisions/003-timestamp-auditing-localdatetime.md))
- 공연장은 2단계에서 `venue_id`로 추가한다. 지금 넣지 않아도 나중에 컬럼만 추가하면 되므로 확장을 막지 않는다.

## 4. API

### `GET /api/performances/{performanceId}`

**성공 200**
```json
{
  "id": 1,
  "title": "뮤지컬 예시",
  "description": "공연 소개",
  "runningTimeMinutes": 150
}
```
- 엔티티를 그대로 반환하지 않고 응답 DTO로 변환한다.
- `createdAt`, `updatedAt`은 내부 관리용이라 응답에 넣지 않는다.

**실패**: `ProblemDetail`(RFC 9457) 형식, `Content-Type: application/problem+json`

| 상황 | 상태 코드 | 예시 `detail` |
|---|---|---|
| 해당 ID의 공연이 없음 | 404 | 공연을 찾을 수 없습니다. id=999 |
| ID가 숫자가 아님 (`/api/performances/abc`) | 400 | 잘못된 요청 형식입니다. |
| ID가 1 미만 (`0`, `-1`) | 400 | 공연 ID는 1 이상이어야 합니다. |

```json
{
  "type": "about:blank",
  "title": "Not Found",
  "status": 404,
  "detail": "공연을 찾을 수 없습니다. id=999",
  "instance": "/api/performances/999"
}
```
- `instance`는 Spring이 자동으로 채우지 않아(구현 시 확인) 예외 처리기에서 요청 경로(쿼리 스트링 제외)로 채운다. T2, T3, T5에서 확인한다.

## 5. 엣지 케이스

- ID가 `Long` 범위를 넘는 경우 (`/api/performances/99999999999999999999`) → 400
- `description`이 NULL인 공연 → 200, `"description": null`
- 서버 내부 오류(DB 연결 끊김 등) → 500. 응답에 스택 트레이스나 SQL을 노출하지 않는다. 테스트 T5로 확인한다.

## 6. 테스트 계획

| # | 종류 | 시나리오 | 기대 결과 |
|---|---|---|---|
| T1 | 통합 (MySQL) | 공연을 저장한 뒤 ID로 조회 | 200, 필드 값 일치 |
| T2 | 통합 (MySQL) | 없는 ID로 조회 | 404, ProblemDetail 형식 |
| T3 | 웹 계층 | ID에 `abc`, `0`, `99999999999999999999`(Long 범위 초과) 입력 | 400 |
| T4 | 통합 (MySQL) | `running_time_minutes`가 0인 행을 SQL로 직접 INSERT | DB가 CHECK 제약 위반으로 거부 |
| T5 | 웹 계층 | Service가 예상하지 못한 예외(SQL이 담긴 메시지)를 던짐 | 500, ProblemDetail 형식, 응답에 예외 메시지·SQL·스택 트레이스 없음 |
| T6 | 통합 (MySQL) | `description`이 NULL인 공연을 조회 | 200, `"description": null` (키가 빠지지 않음) |

- 1단계 완료 기준은 **T1 통과**다. T2~T6은 같은 단계에서 추가하는 것을 권장한다.
- T4는 앱의 입력 검증을 거치지 않고 DB 제약만 확인하기 위해 엔티티 저장이 아니라 SQL로 직접 넣는다.
- 테스트 이름은 규칙을 드러내는 한국어로 쓴다. 예: `존재하지_않는_공연을_조회하면_404를_반환한다`

## 7. 결정이 필요한 것

스펙을 확정하기 전에 아래를 정해야 한다. 정한 내용은 `docs/decisions/`에 ADR로 남긴다.

### Q1. 스키마 관리 방식 → **결정: Flyway**

- 근거와 비교: [ADR 001](../decisions/001-schema-migration-flyway.md)
- `ddl-auto`는 `validate` 유지

### Q2. DB 테스트 환경 → **결정: Testcontainers**

- 근거와 비교: [ADR 002](../decisions/002-db-test-testcontainers.md)
- 모든 DB 테스트가 MySQL 8.4 컨테이너 하나를 공유한다.
- 1단계 완료 직후 GitHub Actions CI를 붙인다.

### Q3. ID가 1 미만일 때 처리 → **결정: 400으로 거절**

- 이유: "잘못된 요청"(400)과 "없는 공연"(404)을 구분하고, 이후 모든 API가 따를 입력 검증 방식을 여기서 정한다.
- 숫자가 아닌 ID(타입 변환 실패)와 1 미만 ID(검증 실패)는 서로 다른 예외로 들어오지만, **같은 ProblemDetail 형식의 400**으로 응답한다.
- 감수한 점: 처리할 예외와 테스트가 늘어난다. "존재하지 않는 자원이니 404"라는 반론도 있으나, 이 프로젝트는 400으로 일관한다.
- 확인 필요: Spring Boot 4에서 `@PathVariable` 검증 실패 시 발생하는 예외 종류는 구현 전에 공식 문서로 확인한다.

### Q4. 생성·수정 시각 처리 → **결정: JPA Auditing + `LocalDateTime`(Asia/Seoul)**

- 근거와 비교: [ADR 003](../decisions/003-timestamp-auditing-localdatetime.md)
- `Clock` 빈 하나를 auditing과 도메인 시간 계산이 함께 쓴다.

### Q5. 테스트 범위 → **결정: CHECK 제약(T4)과 500 응답(T5) 모두 포함**

- CHECK 제약: "규칙마다 DB 제약 + 테스트" 원칙에 따라 포함한다.
- 500 응답: 이 스펙의 목적이 오류 응답 형식을 포함한 기본 골격을 정하는 것이므로, 1단계에서 만드는 예외 처리기의 500 처리도 함께 검증한다. 막으려는 실수는 예외 처리기가 `e.getMessage()`를 `detail`에 넣어 SQL·테이블 이름이 노출되는 것이다.
- 처음에는 "1단계 완료에 바로 필요하지 않다"는 이유로 제외를 검토했으나, 미래 기능이 아니라 이번 골격의 일부이고 DB 없이 웹 계층 테스트로 가능해 비용이 작다고 보고 포함했다.

## 8. 확정 후 진행 순서 (참고)

1. Q1~Q5 결정과 ADR 작성
2. 변경 파일 목록 확인 (의존성, 마이그레이션, 엔티티, Repository, Service, Controller, 예외 처리, 테스트)
3. T1~T5 테스트 작성 (사용자)
4. 구현 → 테스트 통과 → 리뷰 → 커밋 → PR
   - 브랜치: `feat/performance-query`. PR 설명에 이 기능과 함께 들어가는 **1단계 골격**(Flyway, Testcontainers, 예외 처리기, JPA Auditing·`Clock`, CI)과 ADR 003·004를 명시한다.
