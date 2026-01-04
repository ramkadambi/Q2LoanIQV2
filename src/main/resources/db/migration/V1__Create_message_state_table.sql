-- Flyway migration script to create message_state table
-- Version: 1
-- Description: Creates the message_state table for tracking message processing state

CREATE TABLE message_state (
    message_id UUID PRIMARY KEY,
    correlation_id VARCHAR(100),
    source_system VARCHAR(50) NOT NULL,
    state VARCHAR(20) NOT NULL,
    original_payload CLOB NOT NULL,
    translated_payload CLOB,
    direction VARCHAR(20) NOT NULL,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP,
    processed_at TIMESTAMP,
    retry_count INTEGER NOT NULL DEFAULT 0,
    error_details CLOB,
    
    CONSTRAINT chk_state CHECK (state IN ('RECEIVED', 'TRANSLATED', 'SENT', 'ACKNOWLEDGED', 'FAILED')),
    CONSTRAINT chk_direction CHECK (direction IN ('OUTBOUND', 'INBOUND'))
);

-- Indexes for performance
CREATE INDEX idx_message_state ON message_state(state);
CREATE INDEX idx_correlation_id ON message_state(correlation_id);
CREATE INDEX idx_created_at ON message_state(created_at);
CREATE INDEX idx_direction_state ON message_state(direction, state);

-- Comments for documentation
COMMENT ON TABLE message_state IS 'Tracks message state and payloads during processing between Loan IQ and Payment Engine';
COMMENT ON COLUMN message_state.message_id IS 'Unique identifier for the message';
COMMENT ON COLUMN message_state.correlation_id IS 'Correlation ID for linking related messages';
COMMENT ON COLUMN message_state.source_system IS 'Source system (MQ or Kafka)';
COMMENT ON COLUMN message_state.state IS 'Current processing state (RECEIVED, TRANSLATED, SENT, ACKNOWLEDGED, FAILED)';
COMMENT ON COLUMN message_state.original_payload IS 'Original message payload from source system';
COMMENT ON COLUMN message_state.translated_payload IS 'Translated message payload for target system';
COMMENT ON COLUMN message_state.direction IS 'Message direction (OUTBOUND: MQ->Kafka, INBOUND: Kafka->MQ)';
COMMENT ON COLUMN message_state.retry_count IS 'Number of retry attempts';
COMMENT ON COLUMN message_state.error_details IS 'Error details if processing failed';

