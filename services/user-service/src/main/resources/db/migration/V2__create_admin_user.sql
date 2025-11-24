-- =============================================================================
-- Create Default Admin User
-- Version: V2
-- Description: Creates a default admin user for initial system access
-- Note: Password is 'Admin@123' - MUST be changed after first login
-- =============================================================================

-- Insert admin user with BCrypt hashed password
-- Password: Admin@123 (BCrypt hash with 12 rounds)
INSERT INTO users.users (
    id,
    email,
    password_hash,
    first_name,
    last_name,
    role,
    email_verified,
    account_locked,
    failed_login_attempts,
    created_at,
    updated_at,
    version
) VALUES (
    'a0eebc99-9c0b-4ef8-bb6d-6bb9bd380a11',
    'admin@airlinebooking.com',
    '$2a$12$LQv3c1yqBWVHxkd0LHAkCOYz6TtxMQJqhN8/X4.9yO0M5o/OFZxiy',
    'System',
    'Administrator',
    'ADMIN',
    TRUE,
    FALSE,
    0,
    CURRENT_TIMESTAMP,
    CURRENT_TIMESTAMP,
    0
) ON CONFLICT (email) DO NOTHING;

-- Create admin profile
INSERT INTO users.user_profiles (
    user_id,
    preferred_language,
    preferred_currency,
    email_notifications,
    created_at,
    updated_at,
    version
) VALUES (
    'a0eebc99-9c0b-4ef8-bb6d-6bb9bd380a11',
    'en',
    'USD',
    TRUE,
    CURRENT_TIMESTAMP,
    CURRENT_TIMESTAMP,
    0
) ON CONFLICT (user_id) DO NOTHING;
