-- 스펙 001: 공연 테이블
CREATE TABLE performance
(
    id                   BIGINT       NOT NULL AUTO_INCREMENT,
    title                VARCHAR(100) NOT NULL,
    description          TEXT         NULL,
    running_time_minutes INT          NOT NULL,
    created_at           DATETIME(6)  NOT NULL,
    updated_at           DATETIME(6)  NOT NULL,
    PRIMARY KEY (id),
    -- 앱 검증과 별개로 DB가 마지막으로 막는다 (테스트 T4)
    CONSTRAINT chk_performance_running_time_positive CHECK (running_time_minutes > 0)
);
