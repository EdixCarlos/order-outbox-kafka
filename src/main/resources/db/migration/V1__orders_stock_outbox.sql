CREATE TABLE orders (
  id       uuid PRIMARY KEY,
  sku      text NOT NULL,
  quantity integer NOT NULL CHECK (quantity > 0),
  status   text NOT NULL
);

CREATE TABLE stock (
  sku       text PRIMARY KEY,
  available integer NOT NULL CHECK (available >= 0)
);

-- Written in the same transaction as the change it announces.
CREATE TABLE outbox (
  position     bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  event_id     uuid NOT NULL UNIQUE,
  topic        text NOT NULL,
  message_key  text NOT NULL,
  payload      text NOT NULL,
  published_at timestamptz
);
CREATE INDEX outbox_pending ON outbox (position) WHERE published_at IS NULL;

-- Events already handled, so a redelivery has no effect.
CREATE TABLE processed_event (
  event_id     uuid PRIMARY KEY,
  processed_at timestamptz NOT NULL DEFAULT now()
);

INSERT INTO stock (sku, available) VALUES ('KEYBOARD', 10), ('MONITOR', 1);
