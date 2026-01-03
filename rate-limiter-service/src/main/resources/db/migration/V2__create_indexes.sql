-- Create indexes for rate_limit_record table
CREATE INDEX IF NOT EXISTS idx_rate_limit_record_client_id ON rate_limit_record(client_id);
CREATE INDEX IF NOT EXISTS idx_rate_limit_record_key ON rate_limit_record(key);
CREATE INDEX IF NOT EXISTS idx_rate_limit_record_updated_at ON rate_limit_record(updated_at);

-- Create index for rate_limit_config table
CREATE INDEX IF NOT EXISTS idx_rate_limit_config_client_id ON rate_limit_config(client_id);

