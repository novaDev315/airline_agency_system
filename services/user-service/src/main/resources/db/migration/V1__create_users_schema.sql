-- =============================================================================
-- User Service Database Schema
-- Version: V1
-- Description: Initial schema creation for user service
-- =============================================================================

-- Create schema if not exists
CREATE SCHEMA IF NOT EXISTS users;

-- =============================================================================
-- Users Table
-- =============================================================================
CREATE TABLE users.users (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    email VARCHAR(255) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    first_name VARCHAR(100) NOT NULL,
    last_name VARCHAR(100) NOT NULL,
    role VARCHAR(20) NOT NULL DEFAULT 'CUSTOMER',
    email_verified BOOLEAN NOT NULL DEFAULT FALSE,
    email_verification_token VARCHAR(255),
    email_verification_token_expiry TIMESTAMP WITH TIME ZONE,
    password_reset_token VARCHAR(255),
    password_reset_token_expiry TIMESTAMP WITH TIME ZONE,
    account_locked BOOLEAN NOT NULL DEFAULT FALSE,
    failed_login_attempts INTEGER NOT NULL DEFAULT 0,
    last_login_at TIMESTAMP WITH TIME ZONE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    version BIGINT NOT NULL DEFAULT 0,

    CONSTRAINT chk_users_role CHECK (role IN ('CUSTOMER', 'AGENT', 'ADMIN')),
    CONSTRAINT chk_users_email_format CHECK (email ~* '^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Z|a-z]{2,}$')
);

-- Create indexes for users table
CREATE INDEX idx_users_email ON users.users(email);
CREATE INDEX idx_users_role ON users.users(role);
CREATE INDEX idx_users_email_verification_token ON users.users(email_verification_token) WHERE email_verification_token IS NOT NULL;
CREATE INDEX idx_users_password_reset_token ON users.users(password_reset_token) WHERE password_reset_token IS NOT NULL;
CREATE INDEX idx_users_created_at ON users.users(created_at);

-- =============================================================================
-- User Profiles Table
-- =============================================================================
CREATE TABLE users.user_profiles (
    user_id UUID PRIMARY KEY REFERENCES users.users(id) ON DELETE CASCADE,
    phone_number VARCHAR(20),
    date_of_birth DATE,
    gender VARCHAR(20),
    nationality VARCHAR(100),
    passport_number VARCHAR(50),
    passport_expiry DATE,
    passport_country VARCHAR(100),
    address_line1 VARCHAR(255),
    address_line2 VARCHAR(255),
    city VARCHAR(100),
    state VARCHAR(100),
    postal_code VARCHAR(20),
    country VARCHAR(100),
    preferred_language VARCHAR(10) DEFAULT 'en',
    preferred_currency VARCHAR(3) DEFAULT 'USD',
    marketing_opt_in BOOLEAN NOT NULL DEFAULT FALSE,
    sms_notifications BOOLEAN NOT NULL DEFAULT FALSE,
    email_notifications BOOLEAN NOT NULL DEFAULT TRUE,
    frequent_flyer_number VARCHAR(50),
    frequent_flyer_program VARCHAR(100),
    known_traveler_number VARCHAR(50),
    redress_number VARCHAR(50),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    version BIGINT NOT NULL DEFAULT 0
);

-- Create indexes for user_profiles table
CREATE INDEX idx_user_profiles_phone ON users.user_profiles(phone_number) WHERE phone_number IS NOT NULL;

-- =============================================================================
-- User Sessions Table (for refresh token management)
-- =============================================================================
CREATE TABLE users.user_sessions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES users.users(id) ON DELETE CASCADE,
    refresh_token VARCHAR(500) NOT NULL UNIQUE,
    refresh_token_hash VARCHAR(255) NOT NULL,
    device_info VARCHAR(500),
    ip_address VARCHAR(45),
    user_agent VARCHAR(500),
    is_valid BOOLEAN NOT NULL DEFAULT TRUE,
    revoked_at TIMESTAMP WITH TIME ZONE,
    revocation_reason VARCHAR(255),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    last_used_at TIMESTAMP WITH TIME ZONE,
    expires_at TIMESTAMP WITH TIME ZONE NOT NULL
);

-- Create indexes for user_sessions table
CREATE INDEX idx_user_sessions_user_id ON users.user_sessions(user_id);
CREATE INDEX idx_user_sessions_refresh_token ON users.user_sessions(refresh_token);
CREATE INDEX idx_user_sessions_refresh_token_hash ON users.user_sessions(refresh_token_hash) WHERE is_valid = TRUE;
CREATE INDEX idx_user_sessions_expires_at ON users.user_sessions(expires_at);
CREATE INDEX idx_user_sessions_valid ON users.user_sessions(user_id, is_valid) WHERE is_valid = TRUE;

-- =============================================================================
-- Triggers for updated_at timestamps
-- =============================================================================
CREATE OR REPLACE FUNCTION users.update_updated_at_column()
RETURNS TRIGGER AS $$
BEGIN
    NEW.updated_at = CURRENT_TIMESTAMP;
    RETURN NEW;
END;
$$ language 'plpgsql';

CREATE TRIGGER update_users_updated_at
    BEFORE UPDATE ON users.users
    FOR EACH ROW
    EXECUTE FUNCTION users.update_updated_at_column();

CREATE TRIGGER update_user_profiles_updated_at
    BEFORE UPDATE ON users.user_profiles
    FOR EACH ROW
    EXECUTE FUNCTION users.update_updated_at_column();

-- =============================================================================
-- Comments for documentation
-- =============================================================================
COMMENT ON TABLE users.users IS 'Core user accounts table';
COMMENT ON TABLE users.user_profiles IS 'Extended user profile information';
COMMENT ON TABLE users.user_sessions IS 'Active user sessions with refresh tokens';

COMMENT ON COLUMN users.users.role IS 'User role: CUSTOMER, AGENT, or ADMIN';
COMMENT ON COLUMN users.users.version IS 'Optimistic locking version';
COMMENT ON COLUMN users.user_sessions.refresh_token_hash IS 'SHA-256 hash of refresh token for secure lookup';
