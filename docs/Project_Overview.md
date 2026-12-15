# Project Overview — Smart Campus Lost & Found Management System (Console Edition)

**Course:** 25CSE0202 – Programming in Java  
**Architecture:** Pure Core Java Console Application with Local File Persistence (`data/store/*.dat`)

---

## 1. Problem Statement

On a university campus, students frequently lose essential personal items such as wallets, university ID cards, earbuds, chargers, textbooks, and keys. Informal recovery channels (group chats or disconnected paper desk logs) make it difficult for finders and owners to discover each other, search by category/location, or verify ownership safely without exposing confidential item details.

The **Smart Campus Lost & Found Management System** solves this with a centralized, menu-driven Core Java console application featuring automated 100-point candidate matching, a strict **Limited Public Information Policy**, and **compulsory Admin verification** before any item is marked `RETURNED`.

---

## 2. Project Objectives

1. Provide role-based registration and authentication for **Students** and **Admins** (`AuthService`, `PasswordUtil` using salted `PBKDF2WithHmacSHA256`).
2. Persist structured **Lost** and **Found** item reports in local UTF-8 data files (`data/store/*.dat`) through file-backed DAOs (`LostItemDAO`, `FoundItemDAO`, `BaseDAO`).
3. Protect sensitive Found item details using `PublicFoundItemView` so students only see item name, category, approximate area, date found, and status.
4. Automatically score `(LostItem, FoundItem)` pairs using a transparent 100-point matching algorithm (`MatchingService`, `BackgroundMatcherThread`) and store ranked candidates (`MatchDAO`).
5. Enforce **compulsory Admin verification** on structured student ownership claims before changing item status to `RETURNED` (`ClaimService`, `ClaimDAO`).
6. Deliver read/unread notifications (`NotificationDAO`, `NotificationBroker`), 2D category-status analytics (`ReportService`), text report export (`ReportFileExporter`), CSV import/export (`CsvHandler`), byte-stream backups (`ByteStreamBackupUtil`), and activity logging (`ActivityLogger`).

---

## 3. Scope

### In Scope
- Menu-driven terminal application (`Main.java`, `console.ConsoleApp`) for campus Students and Security Admins.
- Local UTF-8 file persistence across 6 `.dat` stores (`users.dat`, `lost_items.dat`, `found_items.dat`, `matches.dat`, `claims.dat`, `notifications.dat`).
- Rule-based 100-point matching (`Category`, `Item Name`, `Location`, `Date Proximity`).
- Structured claim questionnaire (`ClaimOwnershipDetails`) and Admin side-by-side verification (`AdminClaimReviewData`).
- CSV import/export, text recovery reports, byte-stream backups, `StreamTokenizer` config parsing, and redacted audit logging.
- Automated verification suites and targeted Java concept demos in `src/demos/`.

### Out of Scope (Active Console Edition)
- Live MySQL / Swing desktop runtime (archived separately in `backup_swing_mysql/` and `sql/` for reference; active application uses pure Core Java with zero external runtime JARs).
- Web browser UI, mobile client, or image recognition matching.
- Public self-registration for `ADMIN` accounts (Admins are seeded or provisioned via `AuthService.registerAdmin(...)`).

---

## 4. Functional Requirements

| ID | Requirement | Implementing Component(s) |
|---|---|---|
| **FR-1** | Student registration with duplicate University ID/email & phone/email validation | `ConsoleApp`, `AuthService`, `UserDAO`, `ValidationUtil` |
| **FR-2** | Student & Admin login via University ID or Email | `ConsoleApp`, `AuthService`, `PasswordUtil` |
| **FR-3** | Report Lost Item and Report Found Item with validation & duplicate guards | `ConsoleApp`, `ItemService`, `LostItemDAO`, `FoundItemDAO` |
| **FR-4** | Browse/search Found items (restricted public view) and Lost items (Streams) | `ConsoleApp`, `PublicFoundItemView`, `ItemStreamService`, `CampusItem` |
| **FR-5** | Run Smart Matching in background thread & display 100-pt score | `BackgroundMatcherThread`, `MatchingService`, `MatchDAO` |
| **FR-6** | Submit structured ownership claim (`PENDING`, blocks self-claims/duplicates) | `ConsoleApp`, `ClaimService`, `ClaimDAO`, `ClaimOwnershipDetails` |
| **FR-7** | Admin side-by-side verification (`APPROVE` -> `RETURNED` + close competing claims, or `REJECT`) | `ConsoleApp`, `ClaimService`, `AdminClaimReviewData` |
| **FR-8** | View notifications and mark alerts as read | `ConsoleApp`, `ClaimService`, `NotificationDAO`, `NotificationBroker` |
| **FR-9** | Generate 2D analytics matrix & export formatted `.txt` report | `ReportService`, `ReportFileExporter` |
| **FR-10** | Export/Import CSV and run live dashboard + byte-stream `.dat` backup | `CsvHandler`, `DashboardStatsTask`, `ByteStreamBackupUtil` |

---

## 5. Non-Functional Requirements

- **Security & Privacy:** Salted `PBKDF2WithHmacSHA256` hashing (65,536 iterations); `PublicFoundItemView` strips confidential descriptions, storage locations, and finder IDs; `ActivityLogger` redacts `password`/`secret`/`token` patterns; service-layer RBAC checks block unauthorized student actions.
- **Concurrency Safety:** `synchronized` DAO methods, `BackgroundMatcherThread` duplicate-run lock (`MATCH_LOCK`), `NotificationBroker` (`wait()`/`notifyAll()`), and `DashboardStatsTask`.
- **Reliability:** `try-with-resources` across all file I/O, per-line corruption tolerance when loading `.dat` files, and checked domain exceptions (`InvalidItemException`, `UserNotFoundException`, `DuplicateReportException`, `InvalidClaimException`, `StorageException`).
