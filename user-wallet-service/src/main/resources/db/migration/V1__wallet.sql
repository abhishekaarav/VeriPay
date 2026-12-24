CREATE TABLE users (
    id uuid PRIMARY KEY,
    name varchar(80) NOT NULL,
    email varchar(254) NOT NULL UNIQUE,
    password_hash varchar(60) NOT NULL,
    mpin_hash varchar(60),
    role varchar(16) NOT NULL CHECK (role IN ('ROLE_USER', 'ROLE_ADMIN')),
    version bigint NOT NULL
);

CREATE TABLE wallets (
    id uuid PRIMARY KEY,
    user_id uuid NOT NULL UNIQUE REFERENCES users(id),
    vpa varchar(40) NOT NULL UNIQUE,
    balance numeric(19, 2) NOT NULL CHECK (balance >= 0),
    version bigint NOT NULL
);

CREATE TABLE otp_verifications (
    id uuid PRIMARY KEY,
    user_id uuid NOT NULL REFERENCES users(id),
    expires_at timestamp with time zone NOT NULL,
    verified_at timestamp with time zone,
    consumed_at timestamp with time zone,
    version bigint NOT NULL
);

CREATE INDEX otp_expiry ON otp_verifications(expires_at);

CREATE TABLE refresh_sessions (
    id uuid PRIMARY KEY,
    user_id uuid NOT NULL REFERENCES users(id),
    expires_at timestamp with time zone NOT NULL
);

CREATE INDEX refresh_expiry ON refresh_sessions(expires_at);
