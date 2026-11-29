-- Innovation Module Database Schema
-- Creates tables for OTP verification, chatbot, maps, and health monitoring

-- OTP Tokens Table
CREATE TABLE IF NOT EXISTS otp_tokens (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL,
    otp_hash VARCHAR(255) NOT NULL,
    purpose VARCHAR(50) NOT NULL,
    created_at TIMESTAMP NOT NULL,
    expires_at TIMESTAMP NOT NULL,
    attempt_count INTEGER DEFAULT 0,
    validated BOOLEAN DEFAULT FALSE,
    invalidated BOOLEAN DEFAULT FALSE,
    CONSTRAINT fk_otp_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

-- Chat Sessions Table
CREATE TABLE IF NOT EXISTS chat_sessions (
    id VARCHAR(36) PRIMARY KEY,
    user_id BIGINT NOT NULL,
    started_at TIMESTAMP NOT NULL,
    closed_at TIMESTAMP,
    active BOOLEAN DEFAULT TRUE,
    message_count INTEGER DEFAULT 0,
    CONSTRAINT fk_chat_session_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

-- Chat Messages Table
CREATE TABLE IF NOT EXISTS chat_messages (
    id BIGSERIAL PRIMARY KEY,
    session_id VARCHAR(36) NOT NULL,
    sender VARCHAR(20) NOT NULL,
    content TEXT NOT NULL,
    timestamp TIMESTAMP NOT NULL,
    query_intent VARCHAR(50),
    feedback_rating INTEGER,
    CONSTRAINT fk_chat_message_session FOREIGN KEY (session_id) REFERENCES chat_sessions(id) ON DELETE CASCADE
);

-- Job Locations Table
CREATE TABLE IF NOT EXISTS job_locations (
    id BIGSERIAL PRIMARY KEY,
    job_id BIGINT NOT NULL UNIQUE,
    address VARCHAR(500),
    latitude DOUBLE PRECISION,
    longitude DOUBLE PRECISION,
    geocoded_at TIMESTAMP,
    geocoding_failed BOOLEAN DEFAULT FALSE,
    CONSTRAINT fk_job_location_job FOREIGN KEY (job_id) REFERENCES jobs(id) ON DELETE CASCADE
);

-- API Health Metrics Table
CREATE TABLE IF NOT EXISTS api_health_metrics (
    id BIGSERIAL PRIMARY KEY,
    service_name VARCHAR(50) NOT NULL,
    timestamp TIMESTAMP NOT NULL,
    healthy BOOLEAN NOT NULL,
    response_time_ms BIGINT,
    error_message TEXT,
    http_status_code VARCHAR(10)
);

-- Add phone verification fields to users table
ALTER TABLE users 
ADD COLUMN IF NOT EXISTS phone_number VARCHAR(20),
ADD COLUMN IF NOT EXISTS phone_verified BOOLEAN DEFAULT FALSE,
ADD COLUMN IF NOT EXISTS email_verified BOOLEAN DEFAULT FALSE,
ADD COLUMN IF NOT EXISTS phone_verified_at TIMESTAMP,
ADD COLUMN IF NOT EXISTS email_verified_at TIMESTAMP,
ADD COLUMN IF NOT EXISTS sms_notifications_enabled BOOLEAN DEFAULT TRUE;

-- Add location fields to student_profiles table
ALTER TABLE student_profiles
ADD COLUMN IF NOT EXISTS location_latitude DOUBLE PRECISION,
ADD COLUMN IF NOT EXISTS location_longitude DOUBLE PRECISION,
ADD COLUMN IF NOT EXISTS preferred_work_location VARCHAR(255),
ADD COLUMN IF NOT EXISTS max_commute_distance DOUBLE PRECISION;

-- Comments for documentation
COMMENT ON TABLE otp_tokens IS 'Stores OTP tokens for email/phone verification';
COMMENT ON TABLE chat_sessions IS 'Stores chatbot conversation sessions';
COMMENT ON TABLE chat_messages IS 'Stores individual messages in chat sessions';
COMMENT ON TABLE job_locations IS 'Stores geocoded coordinates for job locations';
COMMENT ON TABLE api_health_metrics IS 'Stores health check metrics for external APIs';
