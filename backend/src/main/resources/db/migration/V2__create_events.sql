-- Events that people can book. event_code is unique across all events.
CREATE TABLE events (
    id              BIGINT         NOT NULL AUTO_INCREMENT PRIMARY KEY,
    event_code      VARCHAR(50)    NOT NULL UNIQUE,
    name            VARCHAR(200)   NOT NULL,
    venue           VARCHAR(200)   NOT NULL,
    category        VARCHAR(50)    NOT NULL,
    event_date_time DATETIME(6)    NOT NULL, -- always stored in UTC
    ticket_price    DECIMAL(10, 2) NOT NULL CHECK (ticket_price >= 0),
    seats_available INTEGER        NOT NULL CHECK (seats_available >= 0)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE INDEX idx_events_date_time ON events (event_date_time);
