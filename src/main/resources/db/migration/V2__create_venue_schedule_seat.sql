-- 스펙 002: 공연장, 좌석, 회차, 회차좌석
CREATE TABLE venue
(
    id         BIGINT       NOT NULL AUTO_INCREMENT,
    name       VARCHAR(100) NOT NULL,
    created_at DATETIME(6)  NOT NULL,
    updated_at DATETIME(6)  NOT NULL,
    PRIMARY KEY (id)
);

-- performance에 행이 있으면 실패한다. 아직 배포한 DB가 없어 기본값 없이 NOT NULL로 추가한다.
ALTER TABLE performance
    ADD COLUMN venue_id BIGINT NOT NULL AFTER id,
    ADD CONSTRAINT fk_performance_venue FOREIGN KEY (venue_id) REFERENCES venue (id);

-- 공연장의 물리적 좌석
CREATE TABLE seat
(
    id          BIGINT      NOT NULL AUTO_INCREMENT,
    venue_id    BIGINT      NOT NULL,
    section     VARCHAR(20) NOT NULL,
    row_label   VARCHAR(10) NOT NULL,
    seat_number INT         NOT NULL,
    created_at  DATETIME(6) NOT NULL,
    updated_at  DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_seat_position UNIQUE (venue_id, section, row_label, seat_number),
    CONSTRAINT fk_seat_venue FOREIGN KEY (venue_id) REFERENCES venue (id),
    CONSTRAINT chk_seat_number_positive CHECK (seat_number > 0)
);

CREATE TABLE schedule
(
    id             BIGINT      NOT NULL AUTO_INCREMENT,
    performance_id BIGINT      NOT NULL,
    starts_at      DATETIME(6) NOT NULL,
    created_at     DATETIME(6) NOT NULL,
    updated_at     DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_schedule_performance_starts_at UNIQUE (performance_id, starts_at),
    CONSTRAINT fk_schedule_performance FOREIGN KEY (performance_id) REFERENCES performance (id)
);

-- 특정 회차의 좌석. 선점·예매의 대상이 된다.
CREATE TABLE schedule_seat
(
    id          BIGINT      NOT NULL AUTO_INCREMENT,
    schedule_id BIGINT      NOT NULL,
    seat_id     BIGINT      NOT NULL,
    price       INT         NOT NULL,
    created_at  DATETIME(6) NOT NULL,
    updated_at  DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_schedule_seat UNIQUE (schedule_id, seat_id),
    CONSTRAINT fk_schedule_seat_schedule FOREIGN KEY (schedule_id) REFERENCES schedule (id),
    CONSTRAINT fk_schedule_seat_seat FOREIGN KEY (seat_id) REFERENCES seat (id),
    CONSTRAINT chk_schedule_seat_price CHECK (price >= 0)
);
