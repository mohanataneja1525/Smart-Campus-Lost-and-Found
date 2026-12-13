# Project Overview — Smart Campus Lost & Found Management System

**Course:** 25CSE0202 – Programming in Java  
**Evaluation Window:** November 25–28, 2026  

---

## 1. Problem Statement

On a university campus, students frequently lose high-value and essential personal items including wallets, university ID cards, earbuds, mobile phones, laptop chargers, textbooks, and keys. Currently, recovery relies on unstructured WhatsApp group messages, peer word-of-mouth, or disconnected physical security desk logs. As a result:
- Finders and owners rarely discover each other in time.
- Searching past reports by category, location, or date is tedious.
- Handovers lack an auditable ownership-proof and verification workflow.

The **Smart Campus Lost & Found Management System** solves this by providing a centralized Java Swing desktop platform backed by MySQL 8.0 with automated candidate matching and compulsory Admin verification.

---

## 2. Project Objectives

1. Provide role-based registration and authentication for **Students** and **Admins** (`AuthService`, `PasswordUtil`).
2. Persist structured **Lost** and **Found** item reports in MySQL using `PreparedStatement` and DAO classes (`LostItemDAO`, `FoundItemDAO`).
3. Automatically evaluate `(LostItem, FoundItem)` pairs using a transparent 100-point scoring algorithm (`MatchingService`) and store ranked candidates (`MatchDAO`).
4. Enforce **compulsory Admin verification** on student ownership claims before changing item status to `RETURNED` (`ClaimService`).
5. Deliver notifications, category-status analytics, formatted text report export, and validated CSV import/export (`NotificationDAO`, `ReportService`, `ReportFileExporter`, `CsvHandler`).
6. Integrate all Core Java concepts from **Lectures 1–54** cleanly and demonstrably for viva evaluation.

---

## 3. Scope

### In Scope
- Desktop Java Swing application (`Main.java`) for campus Students and Security Admins.
- Live MySQL 8.0 persistence across 6 relational tables in `smart_campus_db`.
- Rule-based 100-point matching (`Category`, `Item Name`, `Location`, `Date`).
- CSV import/export, text recovery reports, byte-stream file backups, `StreamTokenizer` config parsing, and activity logging.
- Standalone console demonstrations (`src/demos/`) for targeted syllabus concepts.

### Out of Scope
- Web browser UI, mobile client, or cloud deployment.
- Image upload/computer-vision matching or external SMS/email notifications.
- Self-service Admin registration from the public GUI (Admins are provisioned via SQL or service layer).

---

## 4. Functional Requirements

| ID | Requirement | Implementing Component(s) |
|---|---|---|
| **FR-1** | Student registration with duplicate University ID & email checks | `RegisterFrame`, `AuthService`, `UserDAO` |
| **FR-2** | Student & Admin login via University ID or Email | `LoginFrame`, `AuthService`, `PasswordUtil` |
| **FR-3** | Report Lost Item and Report Found Item with date/field validation | `ReportItemPanel`, `ItemService`, `ValidationUtil` |
| **FR-4** | Browse, search, and filter Lost & Found items by keyword, category, and location | `BrowseItemsPanel`, `ItemStreamService`, `CampusItem.matchesKeyword` |
| **FR-5** | Run Smart Matching (background thread) and display 100-point breakdown | `MatchesPanel`, `BackgroundMatcherThread`, `MatchingService`, `MatchDAO` |
| **FR-6** | Submit ownership claim with proof (Students only) | `ClaimsPanel`, `ClaimService`, `ClaimDAO` |
| **FR-7** | Approve/Reject pending claims (Admins only) → update items to `RETURNED` | `ClaimsPanel`, `ClaimService`, `FoundItemDAO`, `LostItemDAO` |
| **FR-8** | View and mark notifications as read | `NotificationsPanel`, `ClaimService`, `NotificationDAO` |
| **FR-9** | Generate 2D analytics matrix & export text recovery report | `ReportsAnalyticsPanel`, `ReportService`, `ReportFileExporter` |
| **FR-10** | Export/Import Lost & Found items as validated CSV | `CsvImportExportPanel`, `CsvHandler`, `ItemService` |

---

## 5. Non-Functional Requirements

- **Security:** Salted `PBKDF2WithHmacSHA256` password hashing (65,536 iterations); external `db.properties` excluded from Git; least-privilege MySQL user (`SELECT, INSERT, UPDATE, DELETE` only); parameterized SQL via `PreparedStatement`; activity log redaction for `password`/`secret`/`token` patterns.
- **Responsiveness:** Swing `SwingWorker` (`UiTheme.runAsync`) plus `BackgroundMatcherThread` and `DashboardStatsTask` keep the Event Dispatch Thread (EDT) responsive.
- **Reliability:** `try-with-resources` across all JDBC and file I/O operations; checked custom exceptions (`InvalidItemException`, `UserNotFoundException`, `DuplicateReportException`, `InvalidClaimException`, `DatabaseException`).
- **Maintainability:** Clear separation across `models`, `exceptions`, `database`, `dao`, `generics`, `collections`, `services`, `threads`, `filehandling`, `utilities`, `gui`, and `demos`.
