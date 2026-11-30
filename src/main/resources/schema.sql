CREATE TABLE IF NOT EXISTS users (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    name VARCHAR(120) NOT NULL,
    email VARCHAR(255) NOT NULL UNIQUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS items (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    title VARCHAR(200) NOT NULL,
    description TEXT,
    category VARCHAR(40) NOT NULL,
    daily_rate DECIMAL(10,2) NOT NULL,
    available BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT chk_item_rate CHECK (daily_rate >= 0),
    CONSTRAINT chk_item_category CHECK (category IN ('BOOK', 'ELECTRONICS', 'TOOLS', 'SPORTS', 'OTHER'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS rentals (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    item_id BIGINT NOT NULL,
    start_date DATE NOT NULL,
    due_date DATE NOT NULL,
    returned_at TIMESTAMP NULL,
    status VARCHAR(20) NOT NULL,
    total_cost DECIMAL(10,2) NOT NULL,
    CONSTRAINT fk_rental_user FOREIGN KEY (user_id) REFERENCES users(id),
    CONSTRAINT fk_rental_item FOREIGN KEY (item_id) REFERENCES items(id),
    CONSTRAINT chk_rental_dates CHECK (due_date > start_date),
    CONSTRAINT chk_rental_total CHECK (total_cost >= 0),
    CONSTRAINT chk_rental_status CHECK (status IN ('ACTIVE', 'RETURNED', 'CANCELLED')),
    CONSTRAINT chk_returned_state CHECK ((status = 'RETURNED' AND returned_at IS NOT NULL) OR (status <> 'RETURNED' AND returned_at IS NULL)),
    INDEX idx_rentals_user (user_id),
    INDEX idx_rentals_item_status (item_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
