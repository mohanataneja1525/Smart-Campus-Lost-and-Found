# Known Limitations & Future Enhancements

---

## 1. Known Limitations & Architectural Notes

1. **Single-Process Local File Persistence:** All data is persisted in UTF-8 pipe-delimited `.dat` files under `data/store/*.dat` (`BaseDAO`). This eliminates external database setup for viva evaluation, but concurrent multi-JVM processes writing to the same `.dat` files are not supported.
2. **Matching Algorithm Scope:** `MatchingService` uses rule-based String normalization, Jaccard token overlap, category matching, and date proximity (`0–100` points). It does not support image comparison or phonetic spelling correction.
3. **Notification Worker vs. Direct DAO Persistence:** `ConsoleApp` starts `NotificationConsumerThread` (`NotificationBroker`) for asynchronous activity/notification queuing, while `ClaimService` writes claim notifications directly via `NotificationDAO` so unread alerts appear immediately on the next menu refresh.
4. **Admin Provisioning:** Public self-registration in `ConsoleApp` (Option `1`) only registers `STUDENT` accounts (`AuthService.registerStudent`). New `ADMIN` accounts are seeded (`ADM001`) or provisioned via `AuthService.registerAdmin(...)` for security.
5. **Runtime Config Integration:** `TokenConfigParser` demonstrates `StreamTokenizer` parsing on config files, while `MatchingService` uses fixed compile-time weights (`30 / 25 / 25 / 20`) for deterministic evaluation scoring.
6. **Legacy Backup Files:** `backup_swing_mysql/`, `sql/`, `db.properties`, and `lib/mysql-connector-j-9.0.0.jar` remain as reference artifacts from an earlier Swing + MySQL prototype and are not required to compile or run the active console edition.

---

## 2. Potential Future Enhancements

- Optional dynamic weight loading at startup via `TokenConfigParser`.
- Printable handover receipts (`.txt`) generated automatically upon Admin claim approval.
- Student-facing item editing/withdrawal menu option for `OPEN` / `AVAILABLE` reports.
- Multi-user networked persistence (re-enabling a relational DB backend behind the same `dao.*` contracts).
