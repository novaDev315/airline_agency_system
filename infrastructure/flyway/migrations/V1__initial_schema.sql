-- =============================================================================
-- Airline Booking System - Initial Database Schema
-- Migration: V1__initial_schema.sql
-- Description: Creates all core tables for the airline booking system
-- Author: Solution Architect
-- Date: 2025-11-23
-- =============================================================================

-- =============================================================================
-- Extensions
-- =============================================================================
CREATE EXTENSION IF NOT EXISTS "uuid-ossp";
CREATE EXTENSION IF NOT EXISTS "pgcrypto";

-- =============================================================================
-- Custom Types / Enums
-- =============================================================================

-- User roles enum
CREATE TYPE user_role AS ENUM (
    'CUSTOMER',
    'AGENT',
    'SENIOR_AGENT',
    'ADMIN',
    'SUPER_ADMIN'
);

-- Booking status enum (state machine)
CREATE TYPE booking_status AS ENUM (
    'INITIATED',
    'PASSENGER_DETAILS',
    'PAYMENT_PENDING',
    'PAYMENT_AUTHORIZED',
    'TICKETING',
    'CONFIRMED',
    'CANCELLED',
    'REFUND_PENDING',
    'REFUND_PROCESSING',
    'REFUNDED'
);

-- Flight status enum
CREATE TYPE flight_status AS ENUM (
    'SCHEDULED',
    'DELAYED',
    'BOARDING',
    'DEPARTED',
    'IN_FLIGHT',
    'LANDED',
    'ARRIVED',
    'CANCELLED',
    'DIVERTED'
);

-- Payment status enum
CREATE TYPE payment_status AS ENUM (
    'PENDING',
    'AUTHORIZED',
    'CAPTURED',
    'FAILED',
    'CANCELLED',
    'REFUND_PENDING',
    'REFUND_PROCESSING',
    'REFUNDED',
    'PARTIALLY_REFUNDED'
);

-- Payment method enum
CREATE TYPE payment_method AS ENUM (
    'CREDIT_CARD',
    'DEBIT_CARD',
    'PAYPAL',
    'BANK_TRANSFER',
    'APPLE_PAY',
    'GOOGLE_PAY'
);

-- Booking channel enum
CREATE TYPE booking_channel AS ENUM (
    'WEB',
    'MOBILE',
    'AGENT',
    'API',
    'CALL_CENTER'
);

-- GDS provider enum
CREATE TYPE gds_provider AS ENUM (
    'AMADEUS',
    'SABRE',
    'TRAVELPORT',
    'DIRECT'
);

-- Fare class enum
CREATE TYPE fare_class AS ENUM (
    'ECONOMY',
    'PREMIUM_ECONOMY',
    'BUSINESS',
    'FIRST'
);

-- =============================================================================
-- Airlines Reference Table
-- =============================================================================
CREATE TABLE airlines (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    iata_code CHAR(2) NOT NULL UNIQUE,
    icao_code CHAR(3) UNIQUE,
    name VARCHAR(100) NOT NULL,
    country VARCHAR(100),
    logo_url VARCHAR(500),
    is_active BOOLEAN DEFAULT TRUE,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

COMMENT ON TABLE airlines IS 'Reference table for airline information';

-- =============================================================================
-- Airports Reference Table
-- =============================================================================
CREATE TABLE airports (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    iata_code CHAR(3) NOT NULL UNIQUE,
    icao_code CHAR(4) UNIQUE,
    name VARCHAR(200) NOT NULL,
    city VARCHAR(100) NOT NULL,
    country VARCHAR(100) NOT NULL,
    country_code CHAR(2) NOT NULL,
    timezone VARCHAR(50) NOT NULL,
    latitude DECIMAL(10, 7),
    longitude DECIMAL(10, 7),
    is_active BOOLEAN DEFAULT TRUE,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

COMMENT ON TABLE airports IS 'Reference table for airport information';

-- =============================================================================
-- Users Table
-- =============================================================================
CREATE TABLE users (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    email VARCHAR(255) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    first_name VARCHAR(100) NOT NULL,
    last_name VARCHAR(100) NOT NULL,
    role user_role NOT NULL DEFAULT 'CUSTOMER',
    email_verified BOOLEAN DEFAULT FALSE,
    phone VARCHAR(20),
    date_of_birth DATE,
    nationality VARCHAR(100),
    preferred_language CHAR(2) DEFAULT 'en',
    preferred_currency CHAR(3) DEFAULT 'USD',
    is_active BOOLEAN DEFAULT TRUE,
    last_login_at TIMESTAMP WITH TIME ZONE,
    password_changed_at TIMESTAMP WITH TIME ZONE,
    failed_login_attempts INTEGER DEFAULT 0,
    locked_until TIMESTAMP WITH TIME ZONE,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    version INTEGER DEFAULT 1 NOT NULL,

    CONSTRAINT users_email_unique UNIQUE (email),
    CONSTRAINT users_email_format CHECK (email ~* '^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}$')
);

COMMENT ON TABLE users IS 'User accounts for customers, agents, and administrators';
COMMENT ON COLUMN users.version IS 'Optimistic locking version for concurrent updates';

-- =============================================================================
-- User Profiles Table (Extended User Information)
-- =============================================================================
CREATE TABLE user_profiles (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    passport_number VARCHAR(50),
    passport_country VARCHAR(100),
    passport_expiry DATE,
    known_traveler_number VARCHAR(50),
    redress_number VARCHAR(50),
    emergency_contact_name VARCHAR(200),
    emergency_contact_phone VARCHAR(20),
    emergency_contact_relationship VARCHAR(50),
    dietary_preferences VARCHAR(255),
    seat_preferences VARCHAR(100),
    frequent_flyer_programs JSONB DEFAULT '[]'::jsonb,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT user_profiles_user_unique UNIQUE (user_id)
);

COMMENT ON TABLE user_profiles IS 'Extended profile information for users including travel documents';

-- =============================================================================
-- User Sessions Table
-- =============================================================================
CREATE TABLE user_sessions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    token_hash VARCHAR(255) NOT NULL,
    refresh_token_hash VARCHAR(255),
    device_info JSONB,
    ip_address INET,
    user_agent VARCHAR(500),
    expires_at TIMESTAMP WITH TIME ZONE NOT NULL,
    refresh_expires_at TIMESTAMP WITH TIME ZONE,
    revoked_at TIMESTAMP WITH TIME ZONE,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

COMMENT ON TABLE user_sessions IS 'Active user sessions for JWT token management';

-- =============================================================================
-- Flights Table
-- =============================================================================
CREATE TABLE flights (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    flight_number VARCHAR(10) NOT NULL,
    airline_id UUID NOT NULL REFERENCES airlines(id),
    origin_airport CHAR(3) NOT NULL,
    destination_airport CHAR(3) NOT NULL,
    departure_datetime TIMESTAMP WITH TIME ZONE NOT NULL,
    arrival_datetime TIMESTAMP WITH TIME ZONE NOT NULL,
    flight_status flight_status DEFAULT 'SCHEDULED',
    aircraft_type VARCHAR(50),

    -- Availability tracking
    economy_total INTEGER DEFAULT 0,
    economy_available INTEGER DEFAULT 0,
    premium_economy_total INTEGER DEFAULT 0,
    premium_economy_available INTEGER DEFAULT 0,
    business_total INTEGER DEFAULT 0,
    business_available INTEGER DEFAULT 0,
    first_total INTEGER DEFAULT 0,
    first_available INTEGER DEFAULT 0,

    -- Pricing
    base_price_economy DECIMAL(10,2),
    base_price_premium_economy DECIMAL(10,2),
    base_price_business DECIMAL(10,2),
    base_price_first DECIMAL(10,2),
    currency CHAR(3) DEFAULT 'USD',

    -- GDS/Provider information
    gds_provider gds_provider NOT NULL,
    gds_flight_key VARCHAR(255),

    -- Operational fields
    departure_terminal VARCHAR(10),
    arrival_terminal VARCHAR(10),
    departure_gate VARCHAR(10),
    arrival_gate VARCHAR(10),
    flight_duration_minutes INTEGER,
    distance_km INTEGER,
    is_codeshare BOOLEAN DEFAULT FALSE,
    operating_flight_number VARCHAR(10),
    operating_airline_id UUID REFERENCES airlines(id),

    -- Sync tracking
    last_synced_at TIMESTAMP WITH TIME ZONE,
    next_sync_at TIMESTAMP WITH TIME ZONE,

    -- Audit
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    version INTEGER DEFAULT 1 NOT NULL,

    CONSTRAINT flights_datetime_check CHECK (arrival_datetime > departure_datetime),
    CONSTRAINT flights_availability_check CHECK (
        economy_available >= 0 AND economy_available <= economy_total AND
        premium_economy_available >= 0 AND premium_economy_available <= premium_economy_total AND
        business_available >= 0 AND business_available <= business_total AND
        first_available >= 0 AND first_available <= first_total
    )
);

COMMENT ON TABLE flights IS 'Flight inventory with availability and pricing';
COMMENT ON COLUMN flights.gds_flight_key IS 'Unique identifier from GDS provider for booking';

-- =============================================================================
-- Bookings Table
-- =============================================================================
CREATE TABLE bookings (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    booking_reference VARCHAR(6) NOT NULL,
    user_id UUID REFERENCES users(id),
    flight_id UUID NOT NULL REFERENCES flights(id),

    -- State machine
    booking_status booking_status NOT NULL DEFAULT 'INITIATED',

    -- Pricing
    base_amount DECIMAL(10,2) NOT NULL,
    taxes_amount DECIMAL(10,2) DEFAULT 0,
    fees_amount DECIMAL(10,2) DEFAULT 0,
    ancillary_amount DECIMAL(10,2) DEFAULT 0,
    discount_amount DECIMAL(10,2) DEFAULT 0,
    total_amount DECIMAL(10,2) NOT NULL,
    currency CHAR(3) DEFAULT 'USD',

    -- Contact information
    contact_email VARCHAR(255) NOT NULL,
    contact_phone VARCHAR(20),

    -- GDS/PNR information
    gds_pnr VARCHAR(10),
    gds_provider gds_provider,

    -- Booking metadata
    booking_channel booking_channel DEFAULT 'WEB',
    idempotency_key VARCHAR(64),
    fare_class fare_class NOT NULL DEFAULT 'ECONOMY',
    passenger_count INTEGER NOT NULL DEFAULT 1,

    -- Agent information (if booked by agent)
    created_by_agent_id UUID REFERENCES users(id),
    agent_commission DECIMAL(10,2),

    -- Expiration for abandoned bookings
    expires_at TIMESTAMP WITH TIME ZONE,

    -- Special requests
    special_requests TEXT,
    internal_notes TEXT,

    -- Audit
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    confirmed_at TIMESTAMP WITH TIME ZONE,
    cancelled_at TIMESTAMP WITH TIME ZONE,
    version INTEGER DEFAULT 1 NOT NULL,

    CONSTRAINT bookings_reference_unique UNIQUE (booking_reference),
    CONSTRAINT bookings_idempotency_unique UNIQUE (idempotency_key),
    CONSTRAINT bookings_total_check CHECK (total_amount >= 0),
    CONSTRAINT bookings_passenger_check CHECK (passenger_count > 0 AND passenger_count <= 9)
);

COMMENT ON TABLE bookings IS 'Booking records with state machine for reservation lifecycle';
COMMENT ON COLUMN bookings.booking_reference IS '6-character alphanumeric reference (PNR-like)';
COMMENT ON COLUMN bookings.idempotency_key IS 'Client-provided key for duplicate prevention';

-- =============================================================================
-- Booking Passengers Table
-- =============================================================================
CREATE TABLE booking_passengers (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    booking_id UUID NOT NULL REFERENCES bookings(id) ON DELETE CASCADE,
    passenger_type VARCHAR(10) NOT NULL DEFAULT 'ADULT', -- ADULT, CHILD, INFANT

    -- Personal information
    title VARCHAR(10),
    first_name VARCHAR(100) NOT NULL,
    last_name VARCHAR(100) NOT NULL,
    date_of_birth DATE NOT NULL,
    gender VARCHAR(10),
    nationality VARCHAR(100),

    -- Travel documents
    passport_number VARCHAR(50),
    passport_country VARCHAR(100),
    passport_expiry DATE,

    -- Contact (lead passenger)
    email VARCHAR(255),
    phone VARCHAR(20),

    -- Ticket information
    ticket_number VARCHAR(20),
    e_ticket_url VARCHAR(500),

    -- Seating
    seat_number VARCHAR(5),
    seat_preference VARCHAR(20), -- WINDOW, AISLE, MIDDLE

    -- Ancillaries
    baggage_allowance_kg INTEGER,
    extra_baggage_kg INTEGER DEFAULT 0,
    meal_preference VARCHAR(50),
    special_assistance TEXT,

    -- Frequent flyer
    frequent_flyer_airline CHAR(2),
    frequent_flyer_number VARCHAR(50),

    -- Audit
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT booking_passengers_type_check CHECK (passenger_type IN ('ADULT', 'CHILD', 'INFANT'))
);

COMMENT ON TABLE booking_passengers IS 'Passenger details for each booking';

-- =============================================================================
-- Booking State History Table (Audit Trail)
-- =============================================================================
CREATE TABLE booking_state_history (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    booking_id UUID NOT NULL REFERENCES bookings(id) ON DELETE CASCADE,
    from_state booking_status,
    to_state booking_status NOT NULL,
    reason VARCHAR(500),
    changed_by UUID REFERENCES users(id),
    changed_by_type VARCHAR(20) DEFAULT 'USER', -- USER, SYSTEM, AGENT
    ip_address INET,
    user_agent VARCHAR(500),
    metadata JSONB DEFAULT '{}'::jsonb,
    changed_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

COMMENT ON TABLE booking_state_history IS 'Audit trail for booking state transitions';

-- =============================================================================
-- Payments Table
-- =============================================================================
CREATE TABLE payments (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    booking_id UUID NOT NULL REFERENCES bookings(id),

    -- Payment details
    payment_method payment_method NOT NULL,
    payment_provider VARCHAR(20) NOT NULL, -- stripe, paypal, etc.

    -- Transaction tracking
    transaction_id VARCHAR(100),
    authorization_code VARCHAR(50),

    -- Amount
    amount DECIMAL(10,2) NOT NULL,
    currency CHAR(3) DEFAULT 'USD',

    -- Status
    payment_status payment_status NOT NULL DEFAULT 'PENDING',

    -- Card details (tokenized - never store raw)
    card_last_four VARCHAR(4),
    card_brand VARCHAR(20),
    card_expiry_month INTEGER,
    card_expiry_year INTEGER,

    -- 3D Secure
    three_d_secure_status VARCHAR(20),
    three_d_secure_eci VARCHAR(10),

    -- Provider response
    provider_response JSONB,
    failure_code VARCHAR(50),
    failure_message VARCHAR(500),

    -- Timing
    authorized_at TIMESTAMP WITH TIME ZONE,
    captured_at TIMESTAMP WITH TIME ZONE,
    failed_at TIMESTAMP WITH TIME ZONE,

    -- Refund tracking
    refund_amount DECIMAL(10,2) DEFAULT 0,
    refund_reason VARCHAR(500),
    refunded_at TIMESTAMP WITH TIME ZONE,

    -- Audit
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT payments_amount_check CHECK (amount > 0),
    CONSTRAINT payments_refund_check CHECK (refund_amount >= 0 AND refund_amount <= amount)
);

COMMENT ON TABLE payments IS 'Payment transactions for bookings';
COMMENT ON COLUMN payments.card_last_four IS 'Last 4 digits only - full card data stored with payment provider';

-- =============================================================================
-- Payment Audit Table
-- =============================================================================
CREATE TABLE payment_audit (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    payment_id UUID NOT NULL REFERENCES payments(id),
    action VARCHAR(30) NOT NULL, -- AUTHORIZE, CAPTURE, VOID, REFUND, etc.
    amount DECIMAL(10,2),
    currency CHAR(3),
    status VARCHAR(20) NOT NULL,
    gateway_request JSONB,
    gateway_response JSONB,
    error_code VARCHAR(50),
    error_message VARCHAR(500),
    ip_address INET,
    user_agent VARCHAR(500),
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

COMMENT ON TABLE payment_audit IS 'Detailed audit log for all payment operations';

-- =============================================================================
-- Notifications Table
-- =============================================================================
CREATE TABLE notifications (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID REFERENCES users(id),
    booking_id UUID REFERENCES bookings(id),

    -- Notification details
    channel VARCHAR(20) NOT NULL, -- EMAIL, SMS, PUSH
    notification_type VARCHAR(50) NOT NULL, -- BOOKING_CONFIRMATION, PAYMENT_RECEIPT, etc.
    recipient VARCHAR(255) NOT NULL, -- email address or phone number

    -- Content
    subject VARCHAR(255),
    body TEXT,
    template_id VARCHAR(50),
    template_data JSONB,

    -- Status
    status VARCHAR(20) DEFAULT 'PENDING', -- PENDING, SENT, DELIVERED, FAILED, BOUNCED

    -- Provider response
    provider VARCHAR(20), -- sendgrid, twilio, firebase
    provider_message_id VARCHAR(100),
    provider_response JSONB,

    -- Error handling
    error_message VARCHAR(500),
    retry_count INTEGER DEFAULT 0,
    max_retries INTEGER DEFAULT 3,
    next_retry_at TIMESTAMP WITH TIME ZONE,

    -- Timing
    scheduled_at TIMESTAMP WITH TIME ZONE,
    sent_at TIMESTAMP WITH TIME ZONE,
    delivered_at TIMESTAMP WITH TIME ZONE,
    opened_at TIMESTAMP WITH TIME ZONE,
    clicked_at TIMESTAMP WITH TIME ZONE,

    -- Audit
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

COMMENT ON TABLE notifications IS 'Notification tracking for emails, SMS, and push notifications';

-- =============================================================================
-- Outbox Table (Transactional Outbox Pattern for Kafka)
-- =============================================================================
CREATE TABLE outbox_events (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    aggregate_type VARCHAR(100) NOT NULL, -- booking, payment, user, etc.
    aggregate_id UUID NOT NULL,
    event_type VARCHAR(100) NOT NULL, -- BookingCreated, PaymentAuthorized, etc.
    payload JSONB NOT NULL,
    metadata JSONB DEFAULT '{}'::jsonb,
    kafka_topic VARCHAR(100) NOT NULL,
    kafka_key VARCHAR(255),
    status VARCHAR(20) DEFAULT 'PENDING', -- PENDING, PUBLISHED, FAILED
    retry_count INTEGER DEFAULT 0,
    error_message VARCHAR(500),
    published_at TIMESTAMP WITH TIME ZONE,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

COMMENT ON TABLE outbox_events IS 'Transactional outbox for reliable Kafka event publishing';

-- =============================================================================
-- Search Cache Metadata Table
-- =============================================================================
CREATE TABLE search_cache_metadata (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    cache_key VARCHAR(255) NOT NULL UNIQUE,
    search_criteria JSONB NOT NULL,
    result_count INTEGER,
    gds_provider gds_provider,
    response_time_ms INTEGER,
    cached_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    expires_at TIMESTAMP WITH TIME ZONE NOT NULL,
    hit_count INTEGER DEFAULT 0,
    last_accessed_at TIMESTAMP WITH TIME ZONE
);

COMMENT ON TABLE search_cache_metadata IS 'Metadata for flight search cache entries in Redis';

-- =============================================================================
-- System Configuration Table
-- =============================================================================
CREATE TABLE system_config (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    config_key VARCHAR(100) NOT NULL UNIQUE,
    config_value TEXT NOT NULL,
    config_type VARCHAR(20) DEFAULT 'STRING', -- STRING, INTEGER, BOOLEAN, JSON
    description VARCHAR(500),
    is_sensitive BOOLEAN DEFAULT FALSE,
    last_modified_by UUID REFERENCES users(id),
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

COMMENT ON TABLE system_config IS 'Application configuration stored in database';

-- =============================================================================
-- Audit Log Table (General System Audit)
-- =============================================================================
CREATE TABLE audit_log (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    entity_type VARCHAR(50) NOT NULL,
    entity_id UUID NOT NULL,
    action VARCHAR(50) NOT NULL, -- CREATE, UPDATE, DELETE, VIEW
    actor_id UUID REFERENCES users(id),
    actor_type VARCHAR(20) DEFAULT 'USER', -- USER, SYSTEM, AGENT
    actor_ip INET,
    actor_user_agent VARCHAR(500),
    old_values JSONB,
    new_values JSONB,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

COMMENT ON TABLE audit_log IS 'General audit log for tracking entity changes';

-- =============================================================================
-- Seed Data - Airlines
-- =============================================================================
INSERT INTO airlines (iata_code, icao_code, name, country, is_active) VALUES
('AA', 'AAL', 'American Airlines', 'United States', true),
('UA', 'UAL', 'United Airlines', 'United States', true),
('DL', 'DAL', 'Delta Air Lines', 'United States', true),
('BA', 'BAW', 'British Airways', 'United Kingdom', true),
('LH', 'DLH', 'Lufthansa', 'Germany', true),
('AF', 'AFR', 'Air France', 'France', true),
('KL', 'KLM', 'KLM Royal Dutch Airlines', 'Netherlands', true),
('EK', 'UAE', 'Emirates', 'United Arab Emirates', true),
('QR', 'QTR', 'Qatar Airways', 'Qatar', true),
('SQ', 'SIA', 'Singapore Airlines', 'Singapore', true);

-- =============================================================================
-- Seed Data - Major Airports
-- =============================================================================
INSERT INTO airports (iata_code, icao_code, name, city, country, country_code, timezone, latitude, longitude, is_active) VALUES
('JFK', 'KJFK', 'John F. Kennedy International Airport', 'New York', 'United States', 'US', 'America/New_York', 40.6413111, -73.7781391, true),
('LAX', 'KLAX', 'Los Angeles International Airport', 'Los Angeles', 'United States', 'US', 'America/Los_Angeles', 33.9425361, -118.4080744, true),
('ORD', 'KORD', 'O''Hare International Airport', 'Chicago', 'United States', 'US', 'America/Chicago', 41.9741625, -87.9073214, true),
('LHR', 'EGLL', 'Heathrow Airport', 'London', 'United Kingdom', 'GB', 'Europe/London', 51.4700223, -0.4542955, true),
('CDG', 'LFPG', 'Charles de Gaulle Airport', 'Paris', 'France', 'FR', 'Europe/Paris', 49.0096906, 2.5479245, true),
('FRA', 'EDDF', 'Frankfurt Airport', 'Frankfurt', 'Germany', 'DE', 'Europe/Berlin', 50.0379326, 8.5621518, true),
('DXB', 'OMDB', 'Dubai International Airport', 'Dubai', 'United Arab Emirates', 'AE', 'Asia/Dubai', 25.2531745, 55.3656728, true),
('SIN', 'WSSS', 'Singapore Changi Airport', 'Singapore', 'Singapore', 'SG', 'Asia/Singapore', 1.3644256, 103.9914785, true),
('HND', 'RJTT', 'Haneda Airport', 'Tokyo', 'Japan', 'JP', 'Asia/Tokyo', 35.5493932, 139.7798386, true),
('SFO', 'KSFO', 'San Francisco International Airport', 'San Francisco', 'United States', 'US', 'America/Los_Angeles', 37.6213129, -122.3789554, true);

-- =============================================================================
-- Helper Functions
-- =============================================================================

-- Function to generate booking reference (6 alphanumeric chars)
CREATE OR REPLACE FUNCTION generate_booking_reference()
RETURNS VARCHAR(6) AS $$
DECLARE
    chars TEXT := 'ABCDEFGHJKLMNPQRSTUVWXYZ23456789'; -- Excludes confusing chars: I, O, 0, 1
    result VARCHAR(6) := '';
    i INTEGER;
BEGIN
    FOR i IN 1..6 LOOP
        result := result || substr(chars, floor(random() * length(chars) + 1)::integer, 1);
    END LOOP;
    RETURN result;
END;
$$ LANGUAGE plpgsql;

-- Function to auto-generate booking reference on insert
CREATE OR REPLACE FUNCTION set_booking_reference()
RETURNS TRIGGER AS $$
DECLARE
    new_ref VARCHAR(6);
    attempts INTEGER := 0;
BEGIN
    IF NEW.booking_reference IS NULL OR NEW.booking_reference = '' THEN
        LOOP
            new_ref := generate_booking_reference();
            BEGIN
                NEW.booking_reference := new_ref;
                RETURN NEW;
            EXCEPTION WHEN unique_violation THEN
                attempts := attempts + 1;
                IF attempts > 10 THEN
                    RAISE EXCEPTION 'Could not generate unique booking reference after 10 attempts';
                END IF;
            END;
        END LOOP;
    END IF;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

-- Trigger for booking reference generation
CREATE TRIGGER trigger_set_booking_reference
    BEFORE INSERT ON bookings
    FOR EACH ROW
    EXECUTE FUNCTION set_booking_reference();

-- Function to update updated_at timestamp
CREATE OR REPLACE FUNCTION update_updated_at_column()
RETURNS TRIGGER AS $$
BEGIN
    NEW.updated_at = CURRENT_TIMESTAMP;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

-- Apply updated_at trigger to all relevant tables
CREATE TRIGGER trigger_users_updated_at BEFORE UPDATE ON users FOR EACH ROW EXECUTE FUNCTION update_updated_at_column();
CREATE TRIGGER trigger_user_profiles_updated_at BEFORE UPDATE ON user_profiles FOR EACH ROW EXECUTE FUNCTION update_updated_at_column();
CREATE TRIGGER trigger_airlines_updated_at BEFORE UPDATE ON airlines FOR EACH ROW EXECUTE FUNCTION update_updated_at_column();
CREATE TRIGGER trigger_airports_updated_at BEFORE UPDATE ON airports FOR EACH ROW EXECUTE FUNCTION update_updated_at_column();
CREATE TRIGGER trigger_flights_updated_at BEFORE UPDATE ON flights FOR EACH ROW EXECUTE FUNCTION update_updated_at_column();
CREATE TRIGGER trigger_bookings_updated_at BEFORE UPDATE ON bookings FOR EACH ROW EXECUTE FUNCTION update_updated_at_column();
CREATE TRIGGER trigger_booking_passengers_updated_at BEFORE UPDATE ON booking_passengers FOR EACH ROW EXECUTE FUNCTION update_updated_at_column();
CREATE TRIGGER trigger_payments_updated_at BEFORE UPDATE ON payments FOR EACH ROW EXECUTE FUNCTION update_updated_at_column();
CREATE TRIGGER trigger_notifications_updated_at BEFORE UPDATE ON notifications FOR EACH ROW EXECUTE FUNCTION update_updated_at_column();
CREATE TRIGGER trigger_system_config_updated_at BEFORE UPDATE ON system_config FOR EACH ROW EXECUTE FUNCTION update_updated_at_column();

-- Function to auto-log booking state transitions
CREATE OR REPLACE FUNCTION log_booking_state_change()
RETURNS TRIGGER AS $$
BEGIN
    IF OLD.booking_status IS DISTINCT FROM NEW.booking_status THEN
        INSERT INTO booking_state_history (
            booking_id,
            from_state,
            to_state,
            changed_by_type,
            metadata
        ) VALUES (
            NEW.id,
            OLD.booking_status,
            NEW.booking_status,
            'SYSTEM',
            jsonb_build_object('version', NEW.version)
        );
    END IF;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

-- Trigger for booking state change logging
CREATE TRIGGER trigger_booking_state_change
    AFTER UPDATE ON bookings
    FOR EACH ROW
    EXECUTE FUNCTION log_booking_state_change();
