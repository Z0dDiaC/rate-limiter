-- Create rate_limit_config table
CREATE TABLE IF NOT EXISTS rate_limit_config (
    id BIGSERIAL PRIMARY KEY,
    client_id VARCHAR(255) UNIQUE NOT NULL,
    algorithm_type VARCHAR(50) NOT NULL,
    max_requests INTEGER NOT NULL,
    time_window_seconds INTEGER NOT NULL,
    burst_capacity INTEGER,
    refill_rate DOUBLE PRECISION,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Create rate_limit_record table
CREATE TABLE IF NOT EXISTS rate_limit_record (
    id BIGSERIAL PRIMARY KEY,
    client_id VARCHAR(255) NOT NULL,
    key VARCHAR(500) NOT NULL,
    algorithm_type VARCHAR(50) NOT NULL,
    current_count INTEGER DEFAULT 0,
    window_start TIMESTAMP,
    tokens DOUBLE PRECISION,
    last_refill TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (client_id, key)
);

