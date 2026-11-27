CREATE TABLE venues (
    id       UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name     VARCHAR(200) NOT NULL,
    city     VARCHAR(100) NOT NULL,
    address  VARCHAR(300),
    capacity INT NOT NULL CHECK (capacity > 0)
);

CREATE TABLE seats (                  -- physical seats, defined once per venue
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    venue_id    UUID        NOT NULL REFERENCES venues(id) ON DELETE CASCADE,
    section     VARCHAR(30) NOT NULL,
    row_label   VARCHAR(10) NOT NULL,
    seat_number INT         NOT NULL,
    UNIQUE (venue_id, section, row_label, seat_number)
);

CREATE TABLE events (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    venue_id       UUID         NOT NULL REFERENCES venues(id),
    title          VARCHAR(200) NOT NULL,
    description    TEXT,
    category       VARCHAR(50)  NOT NULL,
    starts_at      TIMESTAMPTZ  NOT NULL,
    ends_at        TIMESTAMPTZ,
    sale_starts_at TIMESTAMPTZ  NOT NULL,
    status         VARCHAR(20)  NOT NULL DEFAULT 'DRAFT'
                   CHECK (status IN ('DRAFT', 'ON_SALE', 'SOLD_OUT', 'CANCELLED', 'COMPLETED')),
    created_at     TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE TABLE event_seats (            -- the hot table: locking happens here
    id         UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    event_id   UUID        NOT NULL REFERENCES events(id) ON DELETE CASCADE,
    seat_id    UUID        NOT NULL REFERENCES seats(id),
    price_cents BIGINT     NOT NULL CHECK (price_cents >= 0),
    status     VARCHAR(15) NOT NULL DEFAULT 'AVAILABLE'
               CHECK (status IN ('AVAILABLE', 'HELD', 'BOOKED')),
    held_by    UUID REFERENCES users(id),
    held_until TIMESTAMPTZ,
    version    BIGINT      NOT NULL DEFAULT 0,   -- JPA @Version for optimistic locking
    UNIQUE (event_id, seat_id)
);
