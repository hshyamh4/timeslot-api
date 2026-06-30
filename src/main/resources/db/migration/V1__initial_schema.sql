-- V1__initial_schema.sql
-- Timeslot API initial schema (MySQL 8+)

-- ─── Users ───────────────────────────────────────────────────────────────────
CREATE TABLE users (
    id          CHAR(36)     NOT NULL PRIMARY KEY,
    email       VARCHAR(100) NOT NULL,
    name        VARCHAR(100) NOT NULL,
    created_at  DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at  DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    CONSTRAINT uq_users_email UNIQUE (email)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ─── Calendars ────────────────────────────────────────────────────────────────
CREATE TABLE calendars (
    id          CHAR(36)     NOT NULL PRIMARY KEY,
    name        VARCHAR(150) NOT NULL,
    description VARCHAR(500),
    owner_id    CHAR(36)     NOT NULL,
    created_at  DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at  DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    CONSTRAINT uq_calendars_owner UNIQUE (owner_id),
    CONSTRAINT fk_calendars_owner FOREIGN KEY (owner_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ─── Time Slots ───────────────────────────────────────────────────────────────
CREATE TABLE time_slots (
    id          CHAR(36)    NOT NULL PRIMARY KEY,
    calendar_id CHAR(36)    NOT NULL,
    start_time  DATETIME(6) NOT NULL,
    end_time    DATETIME(6) NOT NULL,
    status      VARCHAR(10) NOT NULL DEFAULT 'FREE',
    version     BIGINT      NOT NULL DEFAULT 0,
    created_at  DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at  DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    CONSTRAINT chk_ts_status    CHECK (status IN ('FREE','BUSY','BOOKED')),
    CONSTRAINT chk_ts_end_after CHECK (end_time > start_time),
    CONSTRAINT fk_ts_calendar   FOREIGN KEY (calendar_id) REFERENCES calendars(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Composite index: all slot range queries filter by calendar_id + start_time
CREATE INDEX idx_ts_calendar_start ON time_slots (calendar_id, start_time);
-- Status filter (list free/busy/booked)
CREATE INDEX idx_ts_status         ON time_slots (status);
-- Range overlap queries
CREATE INDEX idx_ts_start_end      ON time_slots (start_time, end_time);

-- ─── Meetings ─────────────────────────────────────────────────────────────────
CREATE TABLE meetings (
    id           CHAR(36)      NOT NULL PRIMARY KEY,
    time_slot_id CHAR(36)      NOT NULL,
    title        VARCHAR(200)  NOT NULL,
    description  VARCHAR(1000),
    created_at   DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at   DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    CONSTRAINT uq_meetings_slot  UNIQUE (time_slot_id),
    CONSTRAINT fk_meetings_slot  FOREIGN KEY (time_slot_id) REFERENCES time_slots(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ─── Meeting Participants ──────────────────────────────────────────────────────
CREATE TABLE meeting_participants (
    meeting_id        CHAR(36)     NOT NULL,
    participant_email VARCHAR(100) NOT NULL,
    PRIMARY KEY (meeting_id, participant_email),
    CONSTRAINT fk_mp_meeting FOREIGN KEY (meeting_id) REFERENCES meetings(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_mp_email ON meeting_participants (participant_email);
