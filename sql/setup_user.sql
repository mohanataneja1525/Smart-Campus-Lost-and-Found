-- ============================================================================
-- Least-Privilege Application User Setup for smart_campus_db
-- Run this script once as a MySQL privileged user (e.g., root in MySQL Workbench
-- or MySQL CLI) AFTER replacing 'REPLACE_WITH_STRONG_PASSWORD'.
-- ============================================================================

CREATE USER IF NOT EXISTS 'campus_app'@'localhost'
    IDENTIFIED BY 'REPLACE_WITH_STRONG_PASSWORD';

GRANT SELECT, INSERT, UPDATE, DELETE
    ON smart_campus_db.*
    TO 'campus_app'@'localhost';

FLUSH PRIVILEGES;
