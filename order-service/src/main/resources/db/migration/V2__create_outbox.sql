-- Events are stored with the change that caused them and sent to Kafka afterwards.
CREATE TABLE outbox (
    id           bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    event_id     uuid        NOT NULL UNIQUE,
    event_type   varchar(50) NOT NULL,
    order_id     uuid        NOT NULL,
    payload      text        NOT NULL,
    published_at timestamptz
);

CREATE INDEX idx_outbox_pending ON outbox (id) WHERE published_at IS NULL;
