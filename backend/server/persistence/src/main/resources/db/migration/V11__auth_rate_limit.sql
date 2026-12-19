-- Shared rate limit buckets so every backend node sees the same counters.
CREATE TABLE auth_rate_limit (
    bucket VARCHAR(200) NOT NULL,
    window_start TIMESTAMPTZ NOT NULL,
    counter INTEGER NOT NULL CHECK (counter > 0),
    PRIMARY KEY (bucket, window_start)
);
CREATE INDEX idx_auth_rate_limit_window ON auth_rate_limit (window_start);
