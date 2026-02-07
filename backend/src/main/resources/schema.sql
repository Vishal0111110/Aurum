-- =====================================================
-- AURUM Backend - MySQL Database Schema
-- Production-Grade Portfolio Manager Database
-- =====================================================

-- Create Database
CREATE DATABASE IF NOT EXISTS aurum_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE aurum_db;

-- =====================================================
-- 1. Portfolio Table (Root Aggregate)
-- =====================================================
CREATE TABLE IF NOT EXISTS portfolio (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL UNIQUE,
    base_currency CHAR(3) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    
    INDEX idx_portfolio_name (name),
    CHECK (LENGTH(base_currency) = 3),
    CHECK (LENGTH(name) > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- =====================================================
-- 2. Asset Table (Financial Instrument Metadata)
-- =====================================================
CREATE TABLE IF NOT EXISTS asset (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    ticker VARCHAR(20) NOT NULL UNIQUE,
    asset_type VARCHAR(20) NOT NULL,
    exchange VARCHAR(20),
    currency CHAR(3) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    
    INDEX idx_asset_ticker (ticker),
    INDEX idx_asset_type (asset_type),
    CHECK (asset_type IN ('STOCK', 'BOND', 'ETF', 'CASH')),
    CHECK (LENGTH(currency) = 3),
    CHECK (LENGTH(ticker) > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- =====================================================
-- 3. Position Table (Portfolio Holdings)
-- =====================================================
CREATE TABLE IF NOT EXISTS position (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    portfolio_id BIGINT NOT NULL,
    asset_id BIGINT NOT NULL,
    quantity DECIMAL(20, 8) NOT NULL,
    avg_cost DECIMAL(20, 8) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    
    UNIQUE KEY uk_portfolio_asset (portfolio_id, asset_id),
    INDEX idx_position_portfolio (portfolio_id),
    INDEX idx_position_asset (asset_id),
    
    CONSTRAINT fk_position_portfolio FOREIGN KEY (portfolio_id) 
        REFERENCES portfolio(id) ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT fk_position_asset FOREIGN KEY (asset_id) 
        REFERENCES asset(id) ON DELETE CASCADE ON UPDATE CASCADE,
    
    CHECK (quantity >= 0),
    CHECK (avg_cost >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- =====================================================
-- 4. Transaction Table (Immutable Audit Trail)
-- =====================================================
CREATE TABLE IF NOT EXISTS transaction (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    portfolio_id BIGINT NOT NULL,
    asset_id BIGINT NOT NULL,
    txn_type VARCHAR(20) NOT NULL,
    quantity DECIMAL(20, 8) NOT NULL,
    price DECIMAL(20, 8) NOT NULL,
    executed_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    recorded_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    
    INDEX idx_transaction_portfolio (portfolio_id),
    INDEX idx_transaction_asset (asset_id),
    INDEX idx_transaction_executed_at (executed_at),
    INDEX idx_transaction_type (txn_type),
    
    CONSTRAINT fk_transaction_portfolio FOREIGN KEY (portfolio_id) 
        REFERENCES portfolio(id) ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT fk_transaction_asset FOREIGN KEY (asset_id) 
        REFERENCES asset(id) ON DELETE CASCADE ON UPDATE CASCADE,
    
    CHECK (txn_type IN ('BUY', 'SELL', 'ADJUST')),
    CHECK (price >= 0),
    CHECK (executed_at <= recorded_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- =====================================================
-- 5. Price Snapshot Table (Market Data Time Series)
-- =====================================================
CREATE TABLE IF NOT EXISTS price_snapshot (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    asset_id BIGINT NOT NULL,
    price DECIMAL(20, 8) NOT NULL,
    source VARCHAR(50) NOT NULL,
    captured_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    
    INDEX idx_price_asset_captured (asset_id, captured_at),
    INDEX idx_price_captured_at (captured_at),
    INDEX idx_price_source (source),
    
    CONSTRAINT fk_price_snapshot_asset FOREIGN KEY (asset_id) 
        REFERENCES asset(id) ON DELETE CASCADE ON UPDATE CASCADE,
    
    CHECK (price >= 0),
    CHECK (LENGTH(source) > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- =====================================================
-- 5b. Market History Cache Table (Candle Payload Cache)
-- =====================================================
CREATE TABLE IF NOT EXISTS market_history_cache (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    symbol VARCHAR(20) NOT NULL,
    resolution VARCHAR(10) NOT NULL,
    from_timestamp BIGINT NOT NULL,
    to_timestamp BIGINT NOT NULL,
    payload_json LONGTEXT NOT NULL,
    fetched_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    INDEX idx_history_symbol_resolution (symbol, resolution),
    INDEX idx_history_fetched_at (fetched_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- =====================================================
-- 6. Portfolio Snapshot Table (Historical Performance Tracking)
-- =====================================================
CREATE TABLE IF NOT EXISTS portfolio_snapshot (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    portfolio_id BIGINT NOT NULL,
    timestamp TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    total_market_value DECIMAL(19, 4) NOT NULL,
    total_cost DECIMAL(19, 4) NOT NULL,
    unrealized_pnl DECIMAL(19, 4) NOT NULL,
    return_percentage DECIMAL(19, 4) NOT NULL,
    active_positions INT NOT NULL,
    snapshot_source VARCHAR(50) DEFAULT 'AUTO_REFRESH',
    
    INDEX idx_portfolio_snapshot_timestamp (timestamp DESC),
    INDEX idx_portfolio_snapshot_portfolio_time (portfolio_id, timestamp DESC),
    
    CONSTRAINT fk_portfolio_snapshot_portfolio FOREIGN KEY (portfolio_id) 
        REFERENCES portfolio(id) ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- =====================================================
-- 7. Position Snapshot Table (Individual Stock Performance Tracking)
-- =====================================================
CREATE TABLE IF NOT EXISTS position_snapshot (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    position_id BIGINT NOT NULL,
    timestamp TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    quantity DECIMAL(20, 8) NOT NULL,
    current_price DECIMAL(19, 4) NOT NULL,
    market_value DECIMAL(19, 4) NOT NULL,
    cost_basis DECIMAL(19, 4) NOT NULL,
    unrealized_pnl DECIMAL(19, 4) NOT NULL,
    return_percentage DECIMAL(19, 4) NOT NULL,
    snapshot_source VARCHAR(50) DEFAULT 'AUTO_REFRESH',
    
    INDEX idx_position_snapshot_timestamp (timestamp DESC),
    INDEX idx_position_snapshot_position_time (position_id, timestamp DESC),
    
    CONSTRAINT fk_position_snapshot_position FOREIGN KEY (position_id) 
        REFERENCES position(id) ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- =====================================================
-- Initial Data (Optional - for testing)
-- =====================================================

-- Insert test portfolio
INSERT IGNORE INTO portfolio (id, name, base_currency) VALUES 
(1, 'Test Portfolio', 'USD');

-- Insert test assets
INSERT IGNORE INTO asset (id, ticker, asset_type, exchange, currency) VALUES 
(1, 'AAPL', 'STOCK', 'NASDAQ', 'USD'),
(2, 'GOOGL', 'STOCK', 'NASDAQ', 'USD'),
(3, 'BND', 'BOND', 'NYSE', 'USD'),
(4, 'SPY', 'ETF', 'NYSE', 'USD'),
(5, 'CASH', 'CASH', NULL, 'USD');

-- Insert test price snapshots
INSERT IGNORE INTO price_snapshot (asset_id, price, source, captured_at) VALUES 
(1, 180.25, 'YAHOO', NOW()),
(2, 140.50, 'YAHOO', NOW()),
(3, 95.75, 'YAHOO', NOW()),
(4, 450.30, 'YAHOO', NOW()),
(5, 1.00, 'CACHE', NOW());

-- =====================================================
-- Database Verification Queries
-- =====================================================
-- SELECT 'Tables Created Successfully' as Status;
-- SELECT TABLE_NAME FROM INFORMATION_SCHEMA.TABLES WHERE TABLE_SCHEMA = 'aurum_db';
