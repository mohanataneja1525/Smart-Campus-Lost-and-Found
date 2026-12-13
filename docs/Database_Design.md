# Database Design — `smart_campus_db` (MySQL 8.0)

Source DDL: [sql/schema.sql](../sql/schema.sql) | Least-Privilege User Script: [sql/setup_user.sql](../sql/setup_user.sql)

---

## 1. Entity-Relationship Diagram

```mermaid
erDiagram
    USERS ||--o{ LOST_ITEMS : "reports"
    USERS ||--o{ FOUND_ITEMS : "reports"
    USERS ||--o{ CLAIMS : "submits (claimant_id)"
    USERS ||--o{ CLAIMS : "reviews (reviewed_by)"
    USERS ||--o{ NOTIFICATIONS : "receives"
    LOST_ITEMS ||--o{ MATCHES : "lost_id"
    FOUND_ITEMS ||--o{ MATCHES : "found_id"
    LOST_ITEMS o|--o{ CLAIMS : "optional lost_id"
    FOUND_ITEMS ||--o{ CLAIMS : "claimed found_id"

    USERS {
        INT user_id PK
        VARCHAR university_id UK
        VARCHAR full_name
        VARCHAR email UK
        VARCHAR password_hash
        ENUM role
        VARCHAR department
        VARCHAR phone
        VARCHAR office_loc
        TIMESTAMP created_at
    }
    LOST_ITEMS {
        INT lost_id PK
        INT user_id FK
        VARCHAR item_name
        VARCHAR category
        TEXT description
        VARCHAR location
        DATE lost_date
        VARCHAR distinctive_marks
        ENUM status
        TIMESTAMP created_at
    }
    FOUND_ITEMS {
        INT found_id PK
        INT user_id FK
        VARCHAR item_name
        VARCHAR category
        TEXT description
        VARCHAR location
        DATE found_date
        VARCHAR storage_location
        BOOLEAN handed_to_security
        ENUM status
        TIMESTAMP created_at
    }
    MATCHES {
        INT match_id PK
        INT lost_id FK
        INT found_id FK
        DOUBLE match_score
        ENUM match_level
        BOOLEAN admin_reviewed
        TIMESTAMP matched_at
    }
    CLAIMS {
        INT claim_id PK
        INT lost_id FK
        INT found_id FK
        INT claimant_id FK
        TEXT proof_description
        ENUM status
        INT reviewed_by FK
        TEXT review_notes
        TIMESTAMP created_at
        TIMESTAMP reviewed_at
    }
    NOTIFICATIONS {
        INT notification_id PK
        INT user_id FK
        VARCHAR message
        BOOLEAN is_read
        TIMESTAMP created_at
    }
```

---

## 2. Table Specifications (Exact Schema)

### 2.1 `users`
| Column | Type | Constraints | Notes |
|---|---|---|---|
| `user_id` | `INT` | `AUTO_INCREMENT PRIMARY KEY` | Surrogate key |
| `university_id` | `VARCHAR(30)` | `NOT NULL UNIQUE` | Login identifier (e.g. `25CSE001`, `ADM001`) |
| `full_name` | `VARCHAR(100)` | `NOT NULL` | Display name |
| `email` | `VARCHAR(120)` | `NOT NULL UNIQUE` | Alternate login identifier |
| `password_hash` | `VARCHAR(255)` | `NOT NULL` | Salted `PBKDF2WithHmacSHA256` string |
| `role` | `ENUM('STUDENT','ADMIN')` | `NOT NULL DEFAULT 'STUDENT'` | Role-based access control |
| `department` | `VARCHAR(80)` | `NULL` | Used for `Student` |
| `phone` | `VARCHAR(20)` | `NULL` | Contact number |
| `office_loc` | `VARCHAR(100)` | `NULL` | Used for `Admin` |
| `created_at` | `TIMESTAMP` | `NOT NULL DEFAULT CURRENT_TIMESTAMP` | Creation timestamp |

### 2.2 `lost_items`
| Column | Type | Constraints |
|---|---|---|
| `lost_id` | `INT` | `AUTO_INCREMENT PRIMARY KEY` |
| `user_id` | `INT` | `NOT NULL`, `FK fk_lost_user -> users(user_id) ON DELETE CASCADE ON UPDATE CASCADE` |
| `item_name` | `VARCHAR(120)` | `NOT NULL` |
| `category` | `VARCHAR(50)` | `NOT NULL` (indexed: `idx_lost_category`) |
| `description` | `TEXT` | `NOT NULL` |
| `location` | `VARCHAR(120)` | `NOT NULL` |
| `lost_date` | `DATE` | `NOT NULL` |
| `distinctive_marks` | `VARCHAR(200)` | `NULL` |
| `status` | `ENUM('OPEN','MATCHED','CLAIMED','RETURNED')` | `NOT NULL DEFAULT 'OPEN'` (indexed: `idx_lost_status`) |
| `created_at` | `TIMESTAMP` | `NOT NULL DEFAULT CURRENT_TIMESTAMP` |

### 2.3 `found_items`
| Column | Type | Constraints |
|---|---|---|
| `found_id` | `INT` | `AUTO_INCREMENT PRIMARY KEY` |
| `user_id` | `INT` | `NOT NULL`, `FK fk_found_user -> users(user_id) ON DELETE CASCADE ON UPDATE CASCADE` |
| `item_name` | `VARCHAR(120)` | `NOT NULL` |
| `category` | `VARCHAR(50)` | `NOT NULL` (indexed: `idx_found_category`) |
| `description` | `TEXT` | `NOT NULL` |
| `location` | `VARCHAR(120)` | `NOT NULL` |
| `found_date` | `DATE` | `NOT NULL` |
| `storage_location` | `VARCHAR(120)` | `NOT NULL DEFAULT 'Campus Security Desk'` |
| `handed_to_security` | `BOOLEAN` | `NOT NULL DEFAULT FALSE` |
| `status` | `ENUM('AVAILABLE','MATCHED','CLAIMED','RETURNED')` | `NOT NULL DEFAULT 'AVAILABLE'` (indexed: `idx_found_status`) |
| `created_at` | `TIMESTAMP` | `NOT NULL DEFAULT CURRENT_TIMESTAMP` |

### 2.4 `matches`
| Column | Type | Constraints |
|---|---|---|
| `match_id` | `INT` | `AUTO_INCREMENT PRIMARY KEY` |
| `lost_id` | `INT` | `NOT NULL`, `FK fk_match_lost -> lost_items(lost_id) ON DELETE CASCADE ON UPDATE CASCADE` |
| `found_id` | `INT` | `NOT NULL`, `FK fk_match_found -> found_items(found_id) ON DELETE CASCADE ON UPDATE CASCADE` |
| `match_score` | `DOUBLE` | `NOT NULL`, `CHECK (match_score >= 0.0 AND match_score <= 100.0)` (`chk_match_score`) |
| `match_level` | `ENUM('HIGH','POSSIBLE','LOW')` | `NOT NULL` |
| `admin_reviewed` | `BOOLEAN` | `NOT NULL DEFAULT FALSE` |
| `matched_at` | `TIMESTAMP` | `NOT NULL DEFAULT CURRENT_TIMESTAMP` |
| *Unique Key* | `(lost_id, found_id)` | `uq_lost_found_pair` prevents duplicate pair rows |

### 2.5 `claims`
| Column | Type | Constraints |
|---|---|---|
| `claim_id` | `INT` | `AUTO_INCREMENT PRIMARY KEY` |
| `lost_id` | `INT` | `NULL`, `FK fk_claim_lost -> lost_items(lost_id) ON DELETE SET NULL ON UPDATE CASCADE` |
| `found_id` | `INT` | `NOT NULL`, `FK fk_claim_found -> found_items(found_id) ON DELETE CASCADE ON UPDATE CASCADE` |
| `claimant_id` | `INT` | `NOT NULL`, `FK fk_claim_claimant -> users(user_id) ON DELETE CASCADE ON UPDATE CASCADE` |
| `proof_description` | `TEXT` | `NOT NULL` |
| `status` | `ENUM('PENDING','APPROVED','REJECTED')` | `NOT NULL DEFAULT 'PENDING'` (indexed: `idx_claims_status`) |
| `reviewed_by` | `INT` | `NULL`, `FK fk_claim_reviewer -> users(user_id) ON DELETE SET NULL ON UPDATE CASCADE` |
| `review_notes` | `TEXT` | `NULL` |
| `created_at` | `TIMESTAMP` | `NOT NULL DEFAULT CURRENT_TIMESTAMP` |
| `reviewed_at` | `TIMESTAMP` | `NULL` |

### 2.6 `notifications`
| Column | Type | Constraints |
|---|---|---|
| `notification_id` | `INT` | `AUTO_INCREMENT PRIMARY KEY` |
| `user_id` | `INT` | `NOT NULL`, `FK fk_notif_user -> users(user_id) ON DELETE CASCADE ON UPDATE CASCADE` |
| `message` | `VARCHAR(500)` | `NOT NULL` |
| `is_read` | `BOOLEAN` | `NOT NULL DEFAULT FALSE` |
| `created_at` | `TIMESTAMP` | `NOT NULL DEFAULT CURRENT_TIMESTAMP` |
| *Index* | `(user_id, is_read)` | `idx_notif_user` |

---

## 3. Application DB Privileges (`sql/setup_user.sql`)

The MySQL application account `'campus_app'@'localhost'` is granted **only DML permissions** (`SELECT, INSERT, UPDATE, DELETE`) on `smart_campus_db.*` — no schema-altering (`DROP`, `ALTER`, `CREATE`) or global privileges.
