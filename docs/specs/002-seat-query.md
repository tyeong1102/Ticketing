# 002. 회차별 좌석 조회 API

- 상태: **초안**. Q1, Q2 결정 전
- 개발 단계: 2단계 (1/4)
- 관련 문서: [2단계 도메인 모델](../domain-model.md)

## 1. 목적

사용자가 회차를 고르고 그 회차의 좌석을 볼 수 있게 한다. 이후 선점(003)과 예매(004)가 가리킬 **회차좌석**을 만드는 것이 핵심이다.

## 2. 범위

**포함**: 공연장·좌석·회차·회차좌석 테이블, 회차별 좌석 조회 API, 공연의 회차 목록 API(Q1)

**제외**: 선점·예매·판매 상태 변경(003 이후), 등록·수정 API(데이터는 SQL로 넣는다), 좌석 배치도 좌표, 페이징

## 3. 데이터 모델

모든 테이블에 `id`, `created_at`, `updated_at`이 있다 (ADR 003). 새 마이그레이션 `V2`로 추가하고 `V1`은 수정하지 않는다 (ADR 001).

| 테이블 | 컬럼 | 제약 |
|---|---|---|
| venue | name VARCHAR(100) | |
| seat | venue_id, section VARCHAR(20), row_label VARCHAR(10), seat_number INT | FK, UNIQUE(venue_id, section, row_label, seat_number), CHECK(seat_number > 0) |
| schedule | performance_id, starts_at DATETIME(6) | FK, UNIQUE(performance_id, starts_at) |
| schedule_seat | schedule_id, seat_id, price INT | FK 2개, UNIQUE(schedule_id, seat_id), CHECK(price >= 0) |
| performance (변경) | venue_id 추가 | FK, NOT NULL |

- 새 컬럼은 모두 NOT NULL이다.
- `starts_at`은 공연장 현지 시각이며 `LocalDateTime`으로 다룬다. 국내 공연만 다루므로 시간대는 저장하지 않는다.
- `price`는 원 단위 정수다. 0원(초대석)을 허용한다.

**주의할 점**
- `performance`에 행이 있는 DB에서는 NOT NULL인 `venue_id` 추가가 실패한다. 아직 배포한 곳이 없으므로 로컬 DB의 공연 데이터만 확인하면 된다.
- 스펙 001의 테스트는 `venue_id` 없이 공연을 넣고 있어 함께 고쳐야 한다.
- "회차좌석의 좌석은 그 공연의 공연장에 속해야 한다"는 규칙은 위 제약으로 막지 못한다. 등록 API를 만들 때 앱에서 검증한다.

## 4. API

### `GET /api/schedules/{scheduleId}/seats`

```json
{
  "scheduleId": 10,
  "seats": [
    {"scheduleSeatId": 501, "section": "A", "row": "3", "number": 5, "price": 120000}
  ]
}
```

- 구역 → 열 → 번호 순으로 정렬한다. 구역과 열은 문자열이라 `"10"`이 `"2"`보다 앞에 온다.
- 선점할 때 쓸 ID는 좌석 ID가 아니라 `scheduleSeatId`다.

### `GET /api/performances/{performanceId}/schedules` (Q1)

```json
{
  "performanceId": 1,
  "schedules": [{"scheduleId": 10, "startsAt": "2026-12-24T19:00:00"}]
}
```

- 시작 시각이 빠른 순으로 정렬한다. 지난 회차도 포함한다.

### 오류

스펙 001과 같은 ProblemDetail 형식을 쓴다. 회차나 공연이 없으면 404, ID 형식이 잘못되면 400이다.

## 5. 엣지 케이스

- 회차는 있지만 좌석이 없음 → 200, 빈 배열 (404와 구분)
- 공연은 있지만 회차가 없음 → 200, 빈 배열
- 같은 좌석이 여러 회차에 있음 → 요청한 회차의 것만 반환
- 좌석이 많아도 쿼리 수가 늘지 않아야 한다 (N+1 방지)

## 6. 테스트 계획

핵심 규칙 테스트가 아니므로 Claude가 작성하고 사용자가 리뷰한다.

| # | 종류 | 시나리오 | 기대 결과 |
|---|---|---|---|
| T1 | 통합 | 회차의 좌석 조회 | 200, 필드 일치, 정렬 순서 |
| T2 | 통합 | 같은 좌석을 쓰는 회차 2개 중 하나 조회 | 해당 회차의 좌석과 가격만 |
| T3 | 통합 | 좌석 없는 회차 / 없는 회차 | 200 빈 배열 / 404 |
| T4 | 통합 | 좌석 2개와 20개인 회차 조회 | 실행된 쿼리 수가 같음 |
| T5 | 통합 | 같은 회차에 같은 좌석을 두 번 INSERT | DB가 UNIQUE 위반으로 거부 |
| T6 | 웹 계층 | 회차 ID에 `abc`, `0` | 400 |
| T7 | 통합 | 공연의 회차 목록 (Q1) | 200, 시작 시각 순 / 회차 없음 빈 배열 / 없는 공연 404 |

## 7. 결정이 필요한 것

### Q1. 공연의 회차 목록 API를 이번에 넣을까?

- 넣기: 공연 → 회차 → 좌석으로 이어지는 흐름이 완성된다. API 하나와 테스트 하나가 늘어난다.
- 빼기: 범위가 작아진다. 회차 ID를 알 방법이 없어 DB를 직접 봐야 한다.

### Q2. 응답에 판매 상태(`status`)를 지금 넣을까?

- 넣기: 응답 모양이 미리 정해진다. 003 전까지는 항상 "예매 가능"인 의미 없는 값이다.
- 003에서 넣기: 상태를 어디에 저장하고 어떻게 계산할지 정한 뒤 넣는다. 필드 추가는 기존 응답을 깨지 않는다.
