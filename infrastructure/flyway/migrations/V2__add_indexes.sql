-- =============================================================================
-- Airline Booking System - Performance Indexes
-- Migration: V2__add_indexes.sql
-- Description: Creates performance indexes for common query patterns
-- Author: Solution Architect
-- Date: 2025-11-23
-- =============================================================================

-- =============================================================================
-- User Table Indexes
-- =============================================================================

-- Email lookup for authentication (partial index for active users)
CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_users_email_active
    ON users(email)
    WHERE is_active = TRUE;

-- Role-based queries for admin panels
CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_users_role
    ON users(role);

-- Last login tracking for security audits
CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_users_last_login
    ON users(last_login_at DESC NULLS LAST)
    WHERE is_active = TRUE;

-- Failed login attempts for security monitoring
CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_users_failed_logins
    ON users(failed_login_attempts)
    WHERE failed_login_attempts > 0;

-- =============================================================================
-- User Sessions Indexes
-- =============================================================================

-- Token lookup for JWT validation
CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_user_sessions_token
    ON user_sessions(token_hash)
    WHERE revoked_at IS NULL;

-- User session lookup
CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_user_sessions_user_active
    ON user_sessions(user_id, expires_at)
    WHERE revoked_at IS NULL;

-- Session cleanup - expired sessions
CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_user_sessions_expires
    ON user_sessions(expires_at)
    WHERE revoked_at IS NULL;

-- =============================================================================
-- Flight Table Indexes (Critical for Search Performance)
-- =============================================================================

-- Primary search index: origin, destination, departure date
CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_flights_search
    ON flights(origin_airport, destination_airport, departure_datetime);

-- Flight status for operational queries
CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_flights_status
    ON flights(flight_status)
    WHERE flight_status NOT IN ('CANCELLED', 'ARRIVED');

-- Airline-specific flight lookup
CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_flights_airline
    ON flights(airline_id, departure_datetime);

-- Flight number lookup (for PNR retrieval)
CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_flights_number
    ON flights(flight_number, departure_datetime);

-- GDS sync - flights needing refresh
CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_flights_sync
    ON flights(next_sync_at)
    WHERE next_sync_at IS NOT NULL AND flight_status = 'SCHEDULED';

-- Availability search - flights with economy seats
CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_flights_economy_available
    ON flights(origin_airport, destination_airport, departure_datetime, base_price_economy)
    WHERE economy_available > 0 AND flight_status = 'SCHEDULED';

-- Availability search - flights with business seats
CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_flights_business_available
    ON flights(origin_airport, destination_airport, departure_datetime, base_price_business)
    WHERE business_available > 0 AND flight_status = 'SCHEDULED';

-- =============================================================================
-- Booking Table Indexes
-- =============================================================================

-- Booking reference lookup (most common query)
CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_bookings_reference
    ON bookings(booking_reference);

-- User booking history
CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_bookings_user_created
    ON bookings(user_id, created_at DESC)
    WHERE user_id IS NOT NULL;

-- Booking status for workflow queries
CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_bookings_status
    ON bookings(booking_status);

-- Active bookings (non-terminal states)
CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_bookings_active
    ON bookings(booking_status, created_at DESC)
    WHERE booking_status NOT IN ('CONFIRMED', 'CANCELLED', 'REFUNDED');

-- Expired bookings cleanup
CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_bookings_expires
    ON bookings(expires_at)
    WHERE expires_at IS NOT NULL AND booking_status IN ('INITIATED', 'PASSENGER_DETAILS', 'PAYMENT_PENDING');

-- Agent bookings
CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_bookings_agent
    ON bookings(created_by_agent_id, created_at DESC)
    WHERE created_by_agent_id IS NOT NULL;

-- Flight booking lookup
CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_bookings_flight
    ON bookings(flight_id);

-- Idempotency key lookup
CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_bookings_idempotency
    ON bookings(idempotency_key)
    WHERE idempotency_key IS NOT NULL;

-- Date range queries for reporting
CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_bookings_created_date
    ON bookings(DATE(created_at));

-- Confirmed bookings for revenue reporting
CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_bookings_confirmed_date
    ON bookings(confirmed_at)
    WHERE booking_status = 'CONFIRMED';

-- =============================================================================
-- Booking Passengers Indexes
-- =============================================================================

-- Passenger lookup by booking
CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_booking_passengers_booking
    ON booking_passengers(booking_id);

-- Ticket number lookup
CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_booking_passengers_ticket
    ON booking_passengers(ticket_number)
    WHERE ticket_number IS NOT NULL;

-- Passport lookup for check-in
CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_booking_passengers_passport
    ON booking_passengers(passport_number)
    WHERE passport_number IS NOT NULL;

-- =============================================================================
-- Booking State History Indexes
-- =============================================================================

-- History by booking (audit trail)
CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_booking_state_history_booking
    ON booking_state_history(booking_id, changed_at DESC);

-- State transitions for analytics
CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_booking_state_history_states
    ON booking_state_history(from_state, to_state);

-- User action tracking
CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_booking_state_history_user
    ON booking_state_history(changed_by, changed_at DESC)
    WHERE changed_by IS NOT NULL;

-- =============================================================================
-- Payments Indexes
-- =============================================================================

-- Payment by booking
CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_payments_booking
    ON payments(booking_id);

-- Transaction lookup
CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_payments_transaction
    ON payments(transaction_id)
    WHERE transaction_id IS NOT NULL;

-- Payment status for reconciliation
CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_payments_status
    ON payments(payment_status);

-- Authorized payments pending capture
CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_payments_authorized
    ON payments(authorized_at)
    WHERE payment_status = 'AUTHORIZED';

-- Refund processing
CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_payments_refund_pending
    ON payments(payment_status, created_at)
    WHERE payment_status IN ('REFUND_PENDING', 'REFUND_PROCESSING');

-- Daily payment reconciliation
CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_payments_captured_date
    ON payments(DATE(captured_at), payment_status)
    WHERE captured_at IS NOT NULL;

-- =============================================================================
-- Payment Audit Indexes
-- =============================================================================

-- Payment audit trail
CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_payment_audit_payment
    ON payment_audit(payment_id, created_at DESC);

-- Audit by action type
CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_payment_audit_action
    ON payment_audit(action, created_at DESC);

-- Failed payment analysis
CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_payment_audit_errors
    ON payment_audit(error_code)
    WHERE error_code IS NOT NULL;

-- =============================================================================
-- Notifications Indexes
-- =============================================================================

-- Notification by user
CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_notifications_user
    ON notifications(user_id, created_at DESC)
    WHERE user_id IS NOT NULL;

-- Notification by booking
CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_notifications_booking
    ON notifications(booking_id)
    WHERE booking_id IS NOT NULL;

-- Pending notifications for processing
CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_notifications_pending
    ON notifications(status, scheduled_at)
    WHERE status = 'PENDING';

-- Failed notifications for retry
CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_notifications_retry
    ON notifications(next_retry_at)
    WHERE status = 'FAILED' AND retry_count < max_retries;

-- Notification delivery tracking
CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_notifications_channel_status
    ON notifications(channel, status, sent_at);

-- =============================================================================
-- Outbox Events Indexes (Kafka Publishing)
-- =============================================================================

-- Pending events for publishing
CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_outbox_pending
    ON outbox_events(status, created_at)
    WHERE status = 'PENDING';

-- Failed events for retry
CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_outbox_failed
    ON outbox_events(status, retry_count)
    WHERE status = 'FAILED';

-- Aggregate event lookup
CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_outbox_aggregate
    ON outbox_events(aggregate_type, aggregate_id);

-- Event type lookup
CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_outbox_event_type
    ON outbox_events(event_type, created_at DESC);

-- =============================================================================
-- Search Cache Metadata Indexes
-- =============================================================================

-- Cache key lookup
CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_search_cache_key
    ON search_cache_metadata(cache_key);

-- Expired cache entries cleanup
CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_search_cache_expires
    ON search_cache_metadata(expires_at)
    WHERE expires_at < CURRENT_TIMESTAMP;

-- Cache analytics - hit count
CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_search_cache_hits
    ON search_cache_metadata(hit_count DESC);

-- =============================================================================
-- Audit Log Indexes
-- =============================================================================

-- Entity audit trail
CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_audit_log_entity
    ON audit_log(entity_type, entity_id, created_at DESC);

-- Actor audit trail
CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_audit_log_actor
    ON audit_log(actor_id, created_at DESC)
    WHERE actor_id IS NOT NULL;

-- Action type lookup
CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_audit_log_action
    ON audit_log(action, created_at DESC);

-- Date-based audit queries
CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_audit_log_date
    ON audit_log(DATE(created_at), entity_type);

-- =============================================================================
-- Airlines/Airports Reference Indexes
-- =============================================================================

-- Airport IATA code lookup
CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_airports_iata
    ON airports(iata_code);

-- Airport city search
CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_airports_city
    ON airports(city, country)
    WHERE is_active = TRUE;

-- Airport name search (case-insensitive)
CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_airports_name_lower
    ON airports(LOWER(name) varchar_pattern_ops)
    WHERE is_active = TRUE;

-- Airline IATA code lookup
CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_airlines_iata
    ON airlines(iata_code)
    WHERE is_active = TRUE;

-- =============================================================================
-- Full-Text Search Indexes (Optional - Enable if needed)
-- =============================================================================

-- Airport full-text search
CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_airports_fts
    ON airports USING gin(
        to_tsvector('english', name || ' ' || city || ' ' || country)
    )
    WHERE is_active = TRUE;

-- Airline full-text search
CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_airlines_fts
    ON airlines USING gin(
        to_tsvector('english', name || ' ' || country)
    )
    WHERE is_active = TRUE;

-- =============================================================================
-- Partial Indexes for Optimistic Locking Queries
-- =============================================================================

-- Active flights version tracking
CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_flights_version
    ON flights(id, version)
    WHERE flight_status = 'SCHEDULED';

-- Active bookings version tracking
CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_bookings_version
    ON bookings(id, version)
    WHERE booking_status NOT IN ('CONFIRMED', 'CANCELLED', 'REFUNDED');

-- =============================================================================
-- Composite Indexes for Complex Queries
-- =============================================================================

-- Dashboard query: User's upcoming bookings
CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_bookings_user_upcoming
    ON bookings(user_id, booking_status, created_at DESC)
    INCLUDE (booking_reference, total_amount, currency, flight_id)
    WHERE booking_status IN ('CONFIRMED', 'PAYMENT_AUTHORIZED', 'TICKETING');

-- Agent dashboard: Today's bookings
CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_bookings_today_agent
    ON bookings(created_by_agent_id, DATE(created_at), booking_status)
    WHERE created_by_agent_id IS NOT NULL;

-- Flight search result sorting: Price + availability
CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_flights_search_price
    ON flights(origin_airport, destination_airport, base_price_economy, departure_datetime)
    WHERE economy_available > 0 AND flight_status = 'SCHEDULED';

-- =============================================================================
-- Statistics Update
-- =============================================================================
ANALYZE airlines;
ANALYZE airports;
ANALYZE users;
ANALYZE user_profiles;
ANALYZE user_sessions;
ANALYZE flights;
ANALYZE bookings;
ANALYZE booking_passengers;
ANALYZE booking_state_history;
ANALYZE payments;
ANALYZE payment_audit;
ANALYZE notifications;
ANALYZE outbox_events;
ANALYZE search_cache_metadata;
ANALYZE audit_log;
