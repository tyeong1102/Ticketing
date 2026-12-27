-- 스펙 003: 좌석 선점 (저장 방식은 ADR 005)

-- 현재 선점 상태. 만료된 값은 지우지 않고 다음 선점이 덮어쓴다.
ALTER TABLE schedule_seat
    ADD COLUMN held_by         BIGINT      NULL AFTER price,
    ADD COLUMN hold_expires_at DATETIME(6) NULL AFTER held_by,
    ADD CONSTRAINT chk_schedule_seat_hold CHECK ((held_by IS NULL) = (hold_expires_at IS NULL));

-- 선점·해제 이력. 추가만 하고 수정하지 않는다. 만료는 따로 남기지 않는다.
CREATE TABLE seat_hold_history
(
    id               BIGINT      NOT NULL AUTO_INCREMENT,
    schedule_seat_id BIGINT      NOT NULL,
    user_id          BIGINT      NOT NULL,
    action           VARCHAR(10) NOT NULL,
    expires_at       DATETIME(6) NULL,
    created_at       DATETIME(6) NOT NULL,
    updated_at       DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_seat_hold_history_schedule_seat FOREIGN KEY (schedule_seat_id) REFERENCES schedule_seat (id),
    CONSTRAINT chk_seat_hold_history_action CHECK (action IN ('HELD', 'RELEASED'))
);
