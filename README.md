# Smart Campus Lost & Found Management System (Terminal Edition)

A **Core Java terminal/console-based application** built for **25CSE0202 – Programming in Java** using OOP, Collections, File Handling, Exception Handling, Multithreading, Lambdas/Streams, and Generics — **with zero external database or GUI dependencies**.

> *(Note: The earlier Swing + MySQL version was safely backed up in `backup_swing_mysql/` before converting the active project to a standalone Console + File Persistence application.)*

---

## Core Features

1. **Menu-Driven Console Interface (`Main` / `ConsoleApp`):** `Scanner` input + clear terminal menus and tables.
2. **Student Registration & Role-Based Login (`AuthService`, `PasswordUtil`):** Salted `PBKDF2WithHmacSHA256` hashing for `Student` and `Admin`.
3. **Lost & Found Reporting (`ItemService`, `LostItemDAO`, `FoundItemDAO`):** Input validation (`ValidationUtil`), duplicate-report guards (`DuplicateReportException`), and automatic persistence in `data/store/*.dat`.
4. **Limited Public Information Policy for Found Items (`PublicFoundItemView`):** Students see only item name, category, approximate area, date found, and status. Confidential descriptions, contents, exact spots, storage locations, and finder IDs are hidden at the service layer.
5. **100-Point Smart Matching (`MatchingService`, `BackgroundMatcherThread`):** Category (`30`) + Name (`25`) + Location (`25`) + Date Proximity (`20`). Advisory only.
6. **Structured Claim Submission & Admin Verification (`ClaimService`):** Students answer ownership verification questions (`PENDING` status); Admins inspect confidential Found details side-by-side with claimant answers to `APPROVE` (`RETURNED`) or `REJECT`.
7. **Notifications, Analytics & CSV (`NotificationDAO`, `ReportService`, `CsvHandler`):** Read/unread alerts, 2D category-status report export, and CSV import/export.

---

## Build & Run (Pure Core Java — Zero External JARs)

### Compile
```powershell
.\build.ps1
```

### Run the Terminal Application
```powershell
.\run.ps1
```

### Seeded Demo Accounts
- **Student:** `25CSE001` / `Student@123` (or `25CSE002` / `Student@123`)
- **Admin:** `ADM001` / `Admin@123`

### Run Automated Verification Suites & Demos
```powershell
.\run.ps1 -MainClass "demos.ConsoleAppVerificationTest"
.\run.ps1 -MainClass "demos.Phase1VerificationTest"
.\run.ps1 -MainClass "demos.Phase6ADemosVerificationTest"
```

Individual viva demos in `src/demos/`:
- `demos.StringPoolAndImmutabilityDemo`
- `demos.ExceptionPropagationDemo`
- `demos.ListIteratorDemo`
- `demos.ThreadLifecycleAndRaceDemo`
- `demos.StreamLazyEvaluationDemo`

---

## Viva Guide

See [docs/VIVA_GUIDE.md](docs/VIVA_GUIDE.md) for architecture notes, file storage details, matching formula, and **30 likely viva questions with short answers**.
