-- ============================================================
--  BIBLIOTHECA — Library Management System
--  MySQL Database Schema
-- ============================================================

CREATE DATABASE IF NOT EXISTS library_db
  CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

USE library_db;

-- ── USERS (Librarian accounts) ────────────────────────────────
CREATE TABLE IF NOT EXISTS users (
    user_id    INT AUTO_INCREMENT PRIMARY KEY,
    username   VARCHAR(50)  UNIQUE NOT NULL,
    password   CHAR(64)     NOT NULL,   -- SHA-256 hash
    full_name  VARCHAR(100),
    role       ENUM('admin','staff') DEFAULT 'staff',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Default admin account: admin / admin123
INSERT INTO users (username, password, full_name, role)
VALUES ('admin', SHA2('admin123', 256), 'System Admin', 'admin')
ON DUPLICATE KEY UPDATE user_id = user_id;

-- ── BOOKS ─────────────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS books (
    isbn             VARCHAR(20)  PRIMARY KEY,
    title            VARCHAR(200) NOT NULL,
    author           VARCHAR(150) NOT NULL,
    genre            VARCHAR(60),
    total_copies     INT  DEFAULT 1,
    available_copies INT  DEFAULT 1,
    published_year   YEAR,
    added_on         DATE DEFAULT (CURRENT_DATE),

    CONSTRAINT chk_copies CHECK (available_copies >= 0),
    CONSTRAINT chk_total  CHECK (total_copies >= 1)
);

-- Sample data
INSERT IGNORE INTO books VALUES
('978-0-13-110362-7','The C Programming Language','Kernighan & Ritchie','Technology',3,2,1988,CURRENT_DATE),
('978-0-14-028329-7','Of Mice and Men','John Steinbeck','Fiction',4,3,1937,CURRENT_DATE),
('978-0-06-112008-4','To Kill a Mockingbird','Harper Lee','Fiction',5,4,1960,CURRENT_DATE),
('978-0-7432-7356-5','Sapiens','Yuval Noah Harari','History',3,1,2011,CURRENT_DATE),
('978-0-14-303943-3','Meditations','Marcus Aurelius','Philosophy',2,2,0180,CURRENT_DATE),
('978-1-4920-7591-2','Clean Code','Robert C. Martin','Technology',4,3,2008,CURRENT_DATE),
('978-0-06-093546-9','A Brief History of Time','Stephen Hawking','Science',2,2,1988,CURRENT_DATE),
('978-0-316-76948-0','The Catcher in the Rye','J.D. Salinger','Fiction',3,0,1951,CURRENT_DATE);

-- ── MEMBERS ───────────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS members (
    member_id   VARCHAR(10)  PRIMARY KEY,
    name        VARCHAR(100) NOT NULL,
    email       VARCHAR(150) UNIQUE NOT NULL,
    phone       VARCHAR(15),
    address     VARCHAR(255),
    joined_date DATE DEFAULT (CURRENT_DATE),
    status      ENUM('Active','Suspended') DEFAULT 'Active'
);

INSERT IGNORE INTO members VALUES
('MEM001','Arjun Sharma','arjun@email.com','9876543210','Chennai','2024-01-15','Active'),
('MEM002','Priya Nair','priya@email.com','9876543211','Kochi','2024-02-20','Active'),
('MEM003','Karthik Raj','karthik@email.com','9876543212','Madurai','2024-03-10','Suspended'),
('MEM004','Divya Menon','divya@email.com','9876543213','Bangalore','2024-04-05','Active'),
('MEM005','Siddharth Kumar','siddharth@email.com','9876543214','Mumbai','2024-05-22','Active');

-- ── TRANSACTIONS (Borrow / Return) ────────────────────────────
CREATE TABLE IF NOT EXISTS transactions (
    txn_id      INT AUTO_INCREMENT PRIMARY KEY,
    member_id   VARCHAR(10)  NOT NULL,
    isbn        VARCHAR(20)  NOT NULL,
    issue_date  DATE         NOT NULL DEFAULT (CURRENT_DATE),
    due_date    DATE         NOT NULL,
    return_date DATE,
    status      ENUM('Active','Returned','Overdue') DEFAULT 'Active',
    fine        DECIMAL(8,2) DEFAULT 0.00,

    FOREIGN KEY (member_id) REFERENCES members(member_id),
    FOREIGN KEY (isbn)      REFERENCES books(isbn)
);

-- ── FINE_RATE configuration ───────────────────────────────────
CREATE TABLE IF NOT EXISTS config (
    config_key   VARCHAR(50) PRIMARY KEY,
    config_value VARCHAR(100)
);
INSERT IGNORE INTO config VALUES ('fine_per_day','2.00');

-- ── EVENT: Auto-mark overdue transactions daily ───────────────
DELIMITER $$
CREATE EVENT IF NOT EXISTS mark_overdue
ON SCHEDULE EVERY 1 DAY
STARTS CURRENT_TIMESTAMP
DO
BEGIN
    UPDATE transactions
    SET status = 'Overdue'
    WHERE status = 'Active'
      AND due_date < CURRENT_DATE;
END$$
DELIMITER ;

-- Enable event scheduler
SET GLOBAL event_scheduler = ON;

-- ── USEFUL VIEWS ─────────────────────────────────────────────
CREATE OR REPLACE VIEW active_borrowals AS
SELECT
    CONCAT('TXN', LPAD(t.txn_id,4,'0')) AS txn_id,
    t.member_id,
    m.name AS member_name,
    t.isbn,
    b.title AS book_title,
    t.issue_date,
    t.due_date,
    t.status,
    GREATEST(0, DATEDIFF(CURRENT_DATE, t.due_date)) AS days_overdue,
    GREATEST(0, DATEDIFF(CURRENT_DATE, t.due_date)) * 2.00 AS calculated_fine
FROM transactions t
JOIN members m ON t.member_id = m.member_id
JOIN books   b ON t.isbn      = b.isbn
WHERE t.status != 'Returned'
ORDER BY t.due_date;

CREATE OR REPLACE VIEW dashboard_stats AS
SELECT
    (SELECT COUNT(*) FROM books)                           AS total_books,
    (SELECT SUM(available_copies) FROM books)              AS available_books,
    (SELECT COUNT(*) FROM members WHERE status='Active')   AS active_members,
    (SELECT COUNT(*) FROM transactions WHERE status='Active') AS currently_borrowed,
    (SELECT COUNT(*) FROM transactions WHERE status='Overdue') AS overdue_count,
    (SELECT COALESCE(SUM(GREATEST(0, DATEDIFF(CURRENT_DATE, due_date)) * 2), 0)
     FROM transactions WHERE status='Overdue')             AS pending_fines;
