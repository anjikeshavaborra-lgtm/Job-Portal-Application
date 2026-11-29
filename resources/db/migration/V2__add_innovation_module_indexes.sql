-- Innovation Module Database Indexes for Performance Optimization
-- These indexes improve query performance for the innovation module features

-- OTP Tokens: Optimize lookup by user and creation time
CREATE INDEX IF NOT EXISTS idx_otp_tokens_user_created 
ON otp_tokens(user_id, created_at);

-- OTP Tokens: Optimize cleanup of expired tokens
CREATE INDEX IF NOT EXISTS idx_otp_tokens_expires_at 
ON otp_tokens(expires_at);

-- Chat Sessions: Optimize lookup by user and active status
CREATE INDEX IF NOT EXISTS idx_chat_sessions_user_active 
ON chat_sessions(user_id, active);

-- Chat Sessions: Optimize cleanup of old sessions
CREATE INDEX IF NOT EXISTS idx_chat_sessions_started_at 
ON chat_sessions(started_at);

-- Chat Messages: Optimize retrieval by session and timestamp
CREATE INDEX IF NOT EXISTS idx_chat_messages_session_timestamp 
ON chat_messages(session_id, timestamp);

-- Chat Messages: Optimize analytics queries by intent
CREATE INDEX IF NOT EXISTS idx_chat_messages_query_intent 
ON chat_messages(query_intent);

-- Job Locations: Optimize lookup by job
CREATE INDEX IF NOT EXISTS idx_job_locations_job_id 
ON job_locations(job_id);

-- Job Locations: Optimize finding jobs without coordinates
CREATE INDEX IF NOT EXISTS idx_job_locations_geocoding 
ON job_locations(latitude, longitude, geocoding_failed);

-- API Health Metrics: Optimize lookup by service and timestamp
CREATE INDEX IF NOT EXISTS idx_api_health_metrics_service_timestamp 
ON api_health_metrics(service_name, timestamp DESC);

-- API Health Metrics: Optimize cleanup of old metrics
CREATE INDEX IF NOT EXISTS idx_api_health_metrics_timestamp 
ON api_health_metrics(timestamp);

-- Applications: Optimize employer queries
CREATE INDEX IF NOT EXISTS idx_applications_job_employer 
ON applications(job_id);

-- Student Profiles: Optimize location-based queries
CREATE INDEX IF NOT EXISTS idx_student_profiles_location 
ON student_profiles(location_latitude, location_longitude);

-- Comments for maintenance
COMMENT ON INDEX idx_otp_tokens_user_created IS 'Optimizes OTP lookup and validation queries';
COMMENT ON INDEX idx_chat_sessions_user_active IS 'Optimizes active session lookup for users';
COMMENT ON INDEX idx_chat_messages_session_timestamp IS 'Optimizes chat history retrieval';
COMMENT ON INDEX idx_job_locations_job_id IS 'Optimizes job location lookup';
COMMENT ON INDEX idx_api_health_metrics_service_timestamp IS 'Optimizes health metrics queries';
