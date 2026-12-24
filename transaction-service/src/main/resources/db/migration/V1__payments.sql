CREATE TABLE commands (
    actor uuid NOT NULL,
    command_key varchar(128) NOT NULL,
    request text NOT NULL,
    result_id uuid,
    result_status text,
    amount numeric(19,2),
    PRIMARY KEY (actor, command_key)
);

CREATE TABLE obligations (
    id uuid PRIMARY KEY,
    group_id uuid,
    kind text NOT NULL CHECK (kind IN ('SPLIT', 'COLLECT')),
    description varchar(100) NOT NULL,
    payer uuid NOT NULL REFERENCES public.users(id),
    payee uuid NOT NULL REFERENCES public.users(id),
    amount numeric(19,2) NOT NULL CHECK (amount > 0),
    status text NOT NULL CHECK (status IN ('PENDING','PROCESSING','PAID','DECLINED')),
    UNIQUE (group_id, payer)
);
CREATE INDEX obligations_payer ON obligations(payer);
CREATE INDEX obligations_payee ON obligations(payee);

CREATE TABLE transfers (
    id uuid PRIMARY KEY,
    sender uuid NOT NULL REFERENCES public.users(id),
    recipient uuid NOT NULL REFERENCES public.users(id),
    amount numeric(19,2) NOT NULL CHECK (amount > 0),
    category text NOT NULL,
    status text NOT NULL CHECK (status IN ('PENDING','FLAGGED','SUCCEEDED','FAILED','BLOCKED','REFUNDED')),
    failure text,
    obligation_id uuid REFERENCES obligations(id),
    spend_day date NOT NULL,
    created_at timestamptz NOT NULL DEFAULT now(),
    CHECK (sender <> recipient)
);
CREATE INDEX daily_spend ON transfers(sender, spend_day);
CREATE INDEX received_transfers ON transfers(recipient, created_at);

CREATE TABLE autopay (
    id uuid PRIMARY KEY,
    sender uuid NOT NULL REFERENCES public.users(id),
    recipient uuid NOT NULL REFERENCES public.users(id),
    amount numeric(19,2) NOT NULL CHECK (amount > 0),
    frequency text NOT NULL,
    next_run timestamptz NOT NULL,
    active boolean NOT NULL DEFAULT true
);
CREATE INDEX due_reminders ON autopay(next_run) WHERE active;

CREATE TABLE disputes (
    id uuid PRIMARY KEY,
    transfer_id uuid NOT NULL UNIQUE REFERENCES transfers(id),
    raised_by uuid NOT NULL REFERENCES public.users(id),
    reason varchar(500) NOT NULL,
    status text NOT NULL DEFAULT 'OPEN',
    reviewed_by uuid REFERENCES public.users(id),
    reviewed_at timestamptz
);

CREATE TABLE payment_outbox (
    event_id uuid PRIMARY KEY,
    payload text NOT NULL,
    created_at timestamptz NOT NULL DEFAULT clock_timestamp(),
    available_at timestamptz NOT NULL DEFAULT now(),
    attempts integer NOT NULL DEFAULT 0,
    published_at timestamptz
);
CREATE INDEX ready_events ON payment_outbox(available_at, created_at) WHERE published_at IS NULL;
