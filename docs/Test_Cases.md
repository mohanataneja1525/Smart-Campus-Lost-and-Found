# Test Cases & Verification Report

All automated verification suites reside in `src/demos/` and execute against isolated temporary directories (`data/test_console_store`, `data/test_comprehensive`), cleaning up temporary files in `finally` blocks so production data under `data/store/` is never modified.

---

## 1. Automated Verification Summary

| Suite Class | Scope | Verified Result |
|---|---|---|
| [Phase1VerificationTest.java](../src/demos/Phase1VerificationTest.java) | OOP hierarchy, polymorphism (`User[]`, `CampusItem[]`), interfaces (`Searchable`, `Verifiable`), static counters, custom exceptions, multi-catch/`finally`, `ValidationUtil`, salted PBKDF2 hashing | **PASSED=9, FAILED=0** |
| [Phase6ADemosVerificationTest.java](../src/demos/Phase6ADemosVerificationTest.java) | Standalone Java concept demos (`StringPoolAndImmutabilityDemo`, `ExceptionPropagationDemo`, `ListIteratorDemo`, `ThreadLifecycleAndRaceDemo`, `StreamLazyEvaluationDemo`) | **PASSED=5, FAILED=0** |
| [ConsoleAppVerificationTest.java](../src/demos/ConsoleAppVerificationTest.java) | End-to-end scripted `ConsoleApp.run()`: registration, login, Found/Lost reporting, `PublicFoundItemView` privacy, Smart Matching privacy, structured Claim submission, Admin block for Students, Admin side-by-side approval, notifications, 2D analytics report, persistence across restart | **PASSED=13, FAILED=0** |
| [ComprehensiveVerificationTest.java](../src/demos/ComprehensiveVerificationTest.java) | Validation edge cases (email spaces, phone format, blank passwords), DAO CRUD & corrupted-line resilience, RBAC, self-claim/foreign-lostId/RETURNED-item blocks, competing claim auto-closure, `CampusDataCache`, Generics (`Repository`, `? extends`, `? super`), `ItemStreamService`, `ReportService`, `CsvHandler`, `ReportFileExporter`, `ByteStreamBackupUtil`, `TokenConfigParser`, `ActivityLogger` redaction, `ThreadCoordinator` (`DashboardStatsTask`, `BackgroundMatcherThread`, `NotificationBroker`), Console Admin Option 6 & EOF exit | **PASSED=23, FAILED=0** |

**Total Automated Assertive Checks:** **50 Passed, 0 Failed** (exit code `0` across all 4 suites).

---

## 2. How to Run All Verification Suites

```powershell
.\build.ps1
.\run.ps1 -MainClass "demos.Phase1VerificationTest"
.\run.ps1 -MainClass "demos.Phase6ADemosVerificationTest"
.\run.ps1 -MainClass "demos.ConsoleAppVerificationTest"
.\run.ps1 -MainClass "demos.ComprehensiveVerificationTest"
```

---

## 3. Manual Interactive Walkthrough Checklist (Before Viva)

1. Run `.\run.ps1` and log in as Student (`25CSE001` / `Student@123`).
2. Browse Found items (Option `5`) and verify confidential descriptions and storage locations are hidden.
3. Submit a Lost item (Option `3`), run Smart Matching (Option `8`), and submit a structured Claim (Option `9`).
4. Log out (Option `12`), log in as Admin (`ADM001` / `Admin@123`), inspect side-by-side verification (Option `10` → `1`), generate analytics (Option `10` → `4`), and run Live Dashboard & Backup (Option `10` → `6`).
