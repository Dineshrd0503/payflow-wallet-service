-- V1__init_schema.sql

CREATE TABLE users (
    id              UUID PRIMARY KEY,
    email           VARCHAR(255) NOT NULL UNIQUE,
    full_name       VARCHAR(150) NOT NULL,
    password_hash   VARCHAR(255) NOT NULL,
    pin_hash        VARCHAR(255),
    role            VARCHAR(30)  NOT NULL DEFAULT 'USER',
    status          VARCHAR(30)  NOT NULL DEFAULT 'ACTIVE',
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

CREATE TABLE wallets (
    id              UUID PRIMARY KEY,
    user_id         UUID         NOT NULL UNIQUE REFERENCES users(id),
    currency        VARCHAR(3)   NOT NULL DEFAULT 'INR',
    balance         BIGINT       NOT NULL DEFAULT 0 CHECK (balance >= 0),
    status          VARCHAR(30)  NOT NULL DEFAULT 'ACTIVE',
    version         BIGINT       NOT NULL DEFAULT 0,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

CREATE TABLE transactions (
    id                  UUID PRIMARY KEY,
    idempotency_key     VARCHAR(100) NOT NULL UNIQUE,
    type                VARCHAR(30)  NOT NULL, -- TOPUP, P2P_TRANSFER, REFUND
    status              VARCHAR(30)  NOT NULL, -- PENDING, COMPLETED, FAILED
    amount              BIGINT       NOT NULL CHECK (amount > 0),
    currency            VARCHAR(3)   NOT NULL DEFAULT 'INR',
    source_wallet_id    UUID         REFERENCES wallets(id),
    target_wallet_id    UUID         REFERENCES wallets(id),
    description         VARCHAR(255),
    created_at          TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

CREATE TABLE ledger_entries (
    id              UUID PRIMARY KEY,
    transaction_id  UUID        NOT NULL REFERENCES transactions(id),
    wallet_id       UUID        NOT NULL REFERENCES wallets(id),
    entry_type      VARCHAR(10) NOT NULL CHECK (entry_type IN ('DEBIT', 'CREDIT')),
    amount          BIGINT      NOT NULL CHECK (amount > 0),
    balance_after   BIGINT      NOT NULL CHECK (balance_after >= 0),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE outbox_events (
    id              UUID PRIMARY KEY,
    aggregate_type  VARCHAR(50)  NOT NULL, -- e.g., PAYMENT
    aggregate_id    UUID         NOT NULL,
    event_type      VARCHAR(100) NOT NULL, -- e.g., PAYMENT_COMPLETED
    payload         JSONB        NOT NULL,
    status          VARCHAR(20)  NOT NULL DEFAULT 'PENDING', -- PENDING, PUBLISHED, FAILED
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    published_at    TIMESTAMPTZ
);

-- Indexes for fast lookups
CREATE INDEX idx_wallets_user_id ON wallets(user_id);
CREATE INDEX idx_transactions_source ON transactions(source_wallet_id);
CREATE INDEX idx_transactions_target ON transactions(target_wallet_id);
CREATE INDEX idx_ledger_wallet_created ON ledger_entries(wallet_id, created_at DESC);
CREATE INDEX idx_outbox_status_created ON outbox_events(status, created_at) WHERE status = 'PENDING';