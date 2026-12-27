CREATE TABLE IF NOT EXISTS history (
    id         SERIAL PRIMARY KEY,
    tool       VARCHAR(32) NOT NULL,
    input      TEXT NOT NULL,
    output     TEXT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_history_created_at ON history (created_at DESC);
