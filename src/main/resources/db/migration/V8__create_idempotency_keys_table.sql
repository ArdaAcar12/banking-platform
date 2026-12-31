-- V8: Idempotency key tablosu
-- Aynı istek tekrarlanmasını engellemek için kullanılır.
-- Key'ler 5 dakika sonra süresi dolar ve temizlenebilir.

CREATE TABLE IF NOT EXISTS idempotency_keys (
    id UUID PRIMARY KEY,
    key_value VARCHAR(255) NOT NULL UNIQUE,
    created_at TIMESTAMP NOT NULL,
    expires_at TIMESTAMP NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_idempotency_keys_expires_at ON idempotency_keys(expires_at);
