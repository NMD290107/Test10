-- ═══════════════════════════════════════════════════════════════════════════
-- auction_system.sql — Schema đầy đủ cho Auction Management System
-- ═══════════════════════════════════════════════════════════════════════════

CREATE DATABASE IF NOT EXISTS auction_system
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE auction_system;

-- ═══════════════════════════════════════════════════════════════════════════
-- BẢNG USERS
-- ═══════════════════════════════════════════════════════════════════════════
CREATE TABLE IF NOT EXISTS users (
                                     id           INT            AUTO_INCREMENT PRIMARY KEY,
                                     first_name   VARCHAR(100)   NOT NULL,
    last_name    VARCHAR(100)   NOT NULL,
    username     VARCHAR(50)    NOT NULL UNIQUE,
    email        VARCHAR(255)   NOT NULL UNIQUE,
    phone        VARCHAR(30)    NOT NULL DEFAULT '',
    password     VARCHAR(255)   NOT NULL,
    address      VARCHAR(500)   DEFAULT '',
    role         ENUM('BIDDER','SELLER','ADMIN') NOT NULL DEFAULT 'BIDDER',
    is_active    BOOLEAN        NOT NULL DEFAULT TRUE,
    balance      DECIMAL(15,2)  DEFAULT 0.00,
    store_name   VARCHAR(255)   DEFAULT NULL,
    rating       DECIMAL(3,2)   DEFAULT 0.00,
    access_level VARCHAR(50)    DEFAULT NULL,
    created_at   TIMESTAMP      DEFAULT CURRENT_TIMESTAMP,
    updated_at   TIMESTAMP      DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_username  (username),
    INDEX idx_email     (email),
    INDEX idx_role      (role)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ═══════════════════════════════════════════════════════════════════════════
-- BẢNG PASSWORD_RESETS
-- ═══════════════════════════════════════════════════════════════════════════
CREATE TABLE IF NOT EXISTS password_resets (
                                               id          INT           AUTO_INCREMENT PRIMARY KEY,
                                               email       VARCHAR(255)  NOT NULL,
    code        VARCHAR(10)   NOT NULL,
    expires_at  BIGINT        NOT NULL,
    created_at  TIMESTAMP     DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_pr_email (email)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ═══════════════════════════════════════════════════════════════════════════
-- BẢNG ITEMS
-- ═══════════════════════════════════════════════════════════════════════════
CREATE TABLE IF NOT EXISTS items (
                                     id              INT            AUTO_INCREMENT PRIMARY KEY,
                                     name            VARCHAR(255)   NOT NULL,
    description     TEXT,
    category        ENUM('Jewelry','Watches','Bags','Fine Art','Cars','Electronics','Others')
    NOT NULL DEFAULT 'Others',
    starting_price  DECIMAL(15,2)  NOT NULL DEFAULT 0.00,
    image_path      VARCHAR(500)   DEFAULT NULL,
    -- Extra fields tuỳ category
    artist          VARCHAR(255)   DEFAULT NULL,  -- Fine Art
    brand           VARCHAR(255)   DEFAULT NULL,  -- Electronics / Watches
    year            INT            DEFAULT NULL,  -- Vehicle / Art
    mileage         DECIMAL(10,2)  DEFAULT NULL,  -- Vehicle
    warranty_months INT            DEFAULT NULL,  -- Electronics
    material        VARCHAR(255)   DEFAULT NULL,  -- Art / Jewelry
    seller_id       INT            NOT NULL,
    created_at      TIMESTAMP      DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (seller_id) REFERENCES users(id) ON DELETE CASCADE,
    INDEX idx_item_category (category),
    INDEX idx_item_seller   (seller_id)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ═══════════════════════════════════════════════════════════════════════════
-- BẢNG AUCTIONS
-- ═══════════════════════════════════════════════════════════════════════════
CREATE TABLE IF NOT EXISTS auctions (
                                        id              INT            AUTO_INCREMENT PRIMARY KEY,
                                        item_id         INT            NOT NULL,
                                        seller_id       INT            NOT NULL,
                                        current_price   DECIMAL(15,2)  NOT NULL,
    highest_bidder  INT            DEFAULT NULL,  -- FK users.id
    status          ENUM('OPEN','RUNNING','FINISHED','PAID','CANCELED')
    NOT NULL DEFAULT 'RUNNING',
    start_time      DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    end_time        DATETIME       NOT NULL,
    created_at      TIMESTAMP      DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP      DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    FOREIGN KEY (item_id)        REFERENCES items(id)  ON DELETE CASCADE,
    FOREIGN KEY (seller_id)      REFERENCES users(id)  ON DELETE CASCADE,
    FOREIGN KEY (highest_bidder) REFERENCES users(id)  ON DELETE SET NULL,
    INDEX idx_auction_status   (status),
    INDEX idx_auction_end_time (end_time)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ═══════════════════════════════════════════════════════════════════════════
-- BẢNG BID_TRANSACTIONS
-- ═══════════════════════════════════════════════════════════════════════════
CREATE TABLE IF NOT EXISTS bid_transactions (
                                                id          INT            AUTO_INCREMENT PRIMARY KEY,
                                                auction_id  INT            NOT NULL,
                                                bidder_id   INT            NOT NULL,
                                                amount      DECIMAL(15,2)  NOT NULL,
    bid_time    TIMESTAMP      DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (auction_id) REFERENCES auctions(id) ON DELETE CASCADE,
    FOREIGN KEY (bidder_id)  REFERENCES users(id)    ON DELETE CASCADE,
    INDEX idx_bid_auction (auction_id),
    INDEX idx_bid_bidder  (bidder_id)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ═══════════════════════════════════════════════════════════════════════════
-- BẢNG COMMENTS
-- ═══════════════════════════════════════════════════════════════════════════
CREATE TABLE IF NOT EXISTS comments (
                                        id          INT    AUTO_INCREMENT PRIMARY KEY,
                                        auction_id  INT    NOT NULL,
                                        user_id     INT    NOT NULL,
                                        content     TEXT   NOT NULL,
                                        created_at  TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                                        FOREIGN KEY (auction_id) REFERENCES auctions(id) ON DELETE CASCADE,
    FOREIGN KEY (user_id)    REFERENCES users(id)    ON DELETE CASCADE,
    INDEX idx_comment_auction (auction_id)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ═══════════════════════════════════════════════════════════════════════════
-- BẢNG WATCHLIST
-- ═══════════════════════════════════════════════════════════════════════════
CREATE TABLE IF NOT EXISTS watchlist (
                                         id          INT  AUTO_INCREMENT PRIMARY KEY,
                                         user_id     INT  NOT NULL,
                                         auction_id  INT  NOT NULL,
                                         added_at    TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                                         UNIQUE KEY uq_watch (user_id, auction_id),
    FOREIGN KEY (user_id)    REFERENCES users(id)    ON DELETE CASCADE,
    FOREIGN KEY (auction_id) REFERENCES auctions(id) ON DELETE CASCADE
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ═══════════════════════════════════════════════════════════════════════════
-- SEED DATA — Users
-- ═══════════════════════════════════════════════════════════════════════════
INSERT INTO users (first_name,last_name,username,email,phone,password,role,access_level,is_active)
VALUES ('Super','Admin','admin','admin@auction.com','0000000000','Admin@123','ADMIN','FULL',TRUE)
    ON DUPLICATE KEY UPDATE id=id;

INSERT INTO users (first_name,last_name,username,email,phone,password,role,balance,is_active)
VALUES ('Nguyen','An','nguyenan','nguyenan@example.com','0901234567','Bidder@123','BIDDER',5000000.00,TRUE)
    ON DUPLICATE KEY UPDATE id=id;

INSERT INTO users (first_name,last_name,username,email,phone,password,role,store_name,rating,is_active)
VALUES ('Tran','Binh','tranbinh','tranbinh@example.com','0912345678','Seller@123','SELLER','Binh Store',4.5,TRUE)
    ON DUPLICATE KEY UPDATE id=id;

-- ═══════════════════════════════════════════════════════════════════════════
-- SEED DATA — Items & Auctions (dữ liệu mẫu để test)
-- ═══════════════════════════════════════════════════════════════════════════
INSERT INTO items (name,description,category,starting_price,seller_id,brand,material) VALUES
                                                                                          ('Rolex Daytona 2024','Classic chronograph watch in excellent condition','Watches',150000.00,3,'Rolex','Stainless Steel'),
                                                                                          ('Diamond Engagement Ring','1.5 carat VS1 clarity diamond ring','Jewelry',8500.00,3,NULL,'18K White Gold'),
                                                                                          ('Hermes Birkin 35','Authentic Birkin bag in Togo leather','Bags',25000.00,3,'Hermes','Togo Leather'),
                                                                                          ('Starry Night Print','High-quality print of Van Gogh masterpiece','Fine Art',1200.00,3,NULL,'Canvas'),
                                                                                          ('Porsche 911 Carrera','2020 Porsche 911, 15,000 km, perfect condition','Cars',120000.00,3,'Porsche',NULL),
                                                                                          ('iPhone 15 Pro Max','Brand new sealed iPhone 15 Pro Max 256GB','Electronics',1200.00,3,'Apple',NULL),
                                                                                          ('Pearl Necklace','18-inch natural pearl necklace with gold clasp','Jewelry',3200.00,3,NULL,'Natural Pearl'),
                                                                                          ('Omega Seamaster','2022 Omega Seamaster 300M, full set','Watches',7500.00,3,'Omega','Stainless Steel'),
                                                                                          ('Louis Vuitton Neverfull','Authentic LV Neverfull MM Damier Ebene','Bags',1800.00,3,'Louis Vuitton','Damier Canvas'),
                                                                                          ('Mona Lisa Fine Print','Museum-quality reproduction on archival paper','Fine Art',850.00,3,NULL,'Archival Paper'),
                                                                                          ('Ferrari 488 GTB','2019 Ferrari 488, 8,000 km, red','Cars',280000.00,3,'Ferrari',NULL),
                                                                                          ('Samsung Galaxy S24 Ultra','New sealed Samsung Galaxy S24 Ultra 512GB','Electronics',1100.00,3,'Samsung',NULL)
    ON DUPLICATE KEY UPDATE id=id;

INSERT INTO auctions (item_id,seller_id,current_price,status,start_time,end_time) VALUES
                                                                                      (1,3,155000.00,'RUNNING',NOW(), DATE_ADD(NOW(), INTERVAL 7  DAY)),
                                                                                      (2,3,9000.00,  'RUNNING',NOW(), DATE_ADD(NOW(), INTERVAL 3  DAY)),
                                                                                      (3,3,26000.00, 'RUNNING',NOW(), DATE_ADD(NOW(), INTERVAL 14 DAY)),
                                                                                      (4,3,1300.00,  'RUNNING',NOW(), DATE_ADD(NOW(), INTERVAL 5  DAY)),
                                                                                      (5,3,125000.00,'RUNNING',NOW(), DATE_ADD(NOW(), INTERVAL 10 DAY)),
                                                                                      (6,3,1250.00,  'RUNNING',NOW(), DATE_ADD(NOW(), INTERVAL 2  DAY)),
                                                                                      (7,3,3400.00,  'RUNNING',NOW(), DATE_ADD(NOW(), INTERVAL 6  DAY)),
                                                                                      (8,3,7800.00,  'RUNNING',NOW(), DATE_ADD(NOW(), INTERVAL 4  DAY)),
                                                                                      (9,3,1900.00,  'RUNNING',NOW(), DATE_ADD(NOW(), INTERVAL 8  DAY)),
                                                                                      (10,3,900.00,  'RUNNING',NOW(), DATE_ADD(NOW(), INTERVAL 12 DAY)),
                                                                                      (11,3,290000.00,'RUNNING',NOW(),DATE_ADD(NOW(), INTERVAL 15 DAY)),
                                                                                      (12,3,1150.00, 'RUNNING',NOW(), DATE_ADD(NOW(), INTERVAL 1  DAY))
    ON DUPLICATE KEY UPDATE id=id;