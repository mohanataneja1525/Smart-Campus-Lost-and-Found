# Pending Work, Known Limitations & Future Enhancements

---

## 1. Known Limitations & Architectural Notes

1. **Matching Algorithm Scope:** `MatchingService` uses rule-based String normalization, Jaccard token overlap, category matching, and date proximity (`0–100` points). It does not support photo similarity or fuzzy phonetic spelling correction.
2. **Notification Worker vs. Direct DAO Persistence:** `AppContext` starts `NotificationConsumerThread` (`NotificationBroker`) for asynchronous notification queuing/activity tracking, while `ClaimService` writes claim notifications directly via `NotificationDAO` inside claim submission/verification transactions so notifications appear immediately in MySQL.
3. **Admin Provisioning:** Public self-registration in `RegisterFrame` only registers `STUDENT` accounts (`AuthService.registerStudent`). New `ADMIN` accounts are provisioned via `sql/schema.sql` or `AuthService.registerAdmin(...)` for security.
4. **Swing Look & Feel / Desktop Constraint:** Requires a desktop JVM display session and local/network connectivity to MySQL 8.0 configured in `db.properties`.
5. **Runtime Config Integration:** `TokenConfigParser` demonstrates `StreamTokenizer` parsing on config files, while `MatchingService` uses fixed compile-time weights (`30 / 25 / 25 / 20`) for predictable evaluation scoring.

---

## 2. Manual Testing Recommended Before Final Viva

- Walk through one complete live interactive workflow in the Swing GUI (`.\run.ps1`):
  1. Register a new student in `RegisterFrame`.
  2. Log in as that student, report a Lost item, log out, log in as `25CSE002` (`Student@123`), and report a matching Found item.
  3. Trigger `Run Smart Matching` in `MatchesPanel`, inspect `Explain Score Breakdown`, and submit an ownership claim in `ClaimsPanel`.
  4. Log in as Admin (`ADM001` / `Admin@123`), approve the claim in `ClaimsPanel`, verify both items change to `RETURNED`, and confirm the student sees the `UNREAD` alert in `NotificationsPanel`.
  5. Test `JFileChooser` CSV Export/Import in `CsvImportExportPanel` and `.txt` report export in `ReportsAnalyticsPanel`.

---

## 3. Potential Future Enhancements

- Image attachment storage (`BLOB` or local asset directory) with preview thumbnails in `BrowseItemsPanel`.
- Optional email alerts (`JavaMail` / campus SMTP) triggered by `NotificationConsumerThread`.
- Configurable matching weights loaded dynamically at startup via `TokenConfigParser`.
- Printable PDF handover receipts upon Admin claim approval.
