-- One row per booking. total_price is stored (not recomputed) so later price changes never alter it.
CREATE TABLE bookings (
    id          BIGINT         NOT NULL AUTO_INCREMENT PRIMARY KEY,
    user_id     BIGINT         NOT NULL,
    event_id    BIGINT         NOT NULL,
    tickets     INTEGER        NOT NULL CHECK (tickets >= 1),
    total_price DECIMAL(10, 2) NOT NULL CHECK (total_price >= 0),
    booked_at   DATETIME(6)    NOT NULL, -- always stored in UTC
    status      VARCHAR(20)    NOT NULL CHECK (status IN ('CONFIRMED', 'CANCELLED')),
    -- MySQL ignores inline "REFERENCES"; the constraint must be declared like this to really exist.
    CONSTRAINT fk_bookings_user  FOREIGN KEY (user_id)  REFERENCES users (id),
    CONSTRAINT fk_bookings_event FOREIGN KEY (event_id) REFERENCES events (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE INDEX idx_bookings_user ON bookings (user_id);
CREATE INDEX idx_bookings_event ON bookings (event_id);
