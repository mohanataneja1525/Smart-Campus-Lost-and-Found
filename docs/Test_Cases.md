# Test Cases & Verification Report

All automated verification suites reside in `src/demos/` and execute against the live local MySQL `smart_campus_db` database (cleaning up temporary rows and files in `finally` blocks).

---

## 1. Automated Verification Summary

| Suite Class | Scope | Verified Result |
|---|---|---|
| [Phase1VerificationTest.java](../src/demos/Phase1VerificationTest.java) | OOP, Polymorphism, Interfaces, Custom Exceptions, Salted PBKDF2, JDBC Driver & Live MySQL Connection | **Passed** (exit code `0`; `Live MySQL smart_campus_db connection: true`) |
| [Phase2VerificationTest.java](../src/demos/Phase2VerificationTest.java) | `UserDAO` lookup + `LostItemDAO` & `FoundItemDAO` CRUD (`insert`, `findById`, `findByUserId`, `findByCategory`, `findByStatus`, `update`, `updateStatus`, `deleteById`) | **PASSED=16, FAILED=0** |
| [Phase3VerificationTest.java](../src/demos/Phase3VerificationTest.java) | Registration & duplicate guards, PBKDF2 login, RBAC, 100-pt Smart Matching, Claim submission + Admin Approve/Reject, Notifications, Generics, Collections, Streams, Reports | **PASSED=21, FAILED=0** |
| [Phase4VerificationTest.java](../src/demos/Phase4VerificationTest.java) | `BackgroundMatcherThread`, `DashboardStatsTask`, Producer-Consumer (`wait`/`notifyAll`), thread-safe `ActivityLogger`, CSV export/import & malformed/missing CSV, `ByteStreamBackupUtil`, `TokenConfigParser`, `ReportFileExporter` | **PASSED=11, FAILED=0** |
| [Phase5GuiVerificationTest.java](../src/demos/Phase5GuiVerificationTest.java) | EDT construction of `LoginFrame`, `RegisterFrame`, `MainPortalFrame` (Student & Admin), email & ID login, `SwingWorker` table/report refresh, report file export | **PASSED=7, FAILED=0** |
| [Phase6ADemosVerificationTest.java](../src/demos/Phase6ADemosVerificationTest.java) | All 6 standalone syllabus demonstrations (`StringPoolAndImmutabilityDemo`, `ExceptionPropagationDemo`, `ListIteratorDemo`, `ThreadLifecycleAndRaceDemo`, `StatementVsPreparedStatementDemo`, `StreamLazyEvaluationDemo`) | **PASSED=6, FAILED=0** |

**Total Automated Assertive Checks (Phases 2–6A):** **61 Passed, 0 Failed** (plus Phase 1 console assertions passing with exit code `0`).

---

## 2. Detailed Scenario Matrix

### Phase 1 & Phase 2 (`Phase1VerificationTest`, `Phase2VerificationTest`)
- **TC-01 (OOP & Polymorphism):** `Student` & `Admin` arrays dispatch `getDashboardTitle()` and `canVerifyClaims()` (`false` vs `true`); `Claim.markVerified()` transitions `isVerified()` from `false` to `true`.
- **TC-02 (Validation & Multi-Catch):** Blank item name and future date (`2099-01-01`) throw `InvalidItemException`; short claim proof triggers multi-catch (`InvalidClaimException | IllegalArgumentException`).
- **TC-03 (Salted PBKDF2):** Hashing `"Student@123"` twice produces distinct hashes (`hash1 != hash2`); `verifyPassword` returns `true` for valid passwords and `false` for wrong passwords.
- **TC-04 (JDBC CRUD):** `LostItem` and `FoundItem` insert (`RETURN_GENERATED_KEYS`), duplicate-report rejection (`DuplicateReportException`), `OPEN` rejection on `FoundItem`, retrieve by ID/User/Category/Status, update/updateStatus, and delete verified in MySQL.

### Phase 3 (`Phase3VerificationTest`)
- **TC-05 (Auth & RBAC):** Registers temp user `P3TEST01`; rejects duplicate `university_id` and `email`; verifies PBKDF2 login for Student and `ADM001` Admin; rejects wrong password; `requireAdmin()` blocks Student.
- **TC-06 (Smart Matching):** High match (`Blue Casio Watch` vs `Blue Casio Watch`, same category/location, 1 day apart) scores `96.0% (HIGH)`; unrelated item (`Red Umbrella`) scores `0.0%` and is excluded from persistence; matching sets `MATCHED` and never `RETURNED`.
- **TC-07 (Claim & Admin Verification):** Blocks Admin from submitting student claim and Student from approving claim; Admin approval updates Claim to `APPROVED`, both items to `RETURNED`, `MatchResult.adminReviewed=true`, and inserts notification; Admin rejection updates Claim to `REJECTED` while `FoundItem` stays `AVAILABLE`; `NotificationDAO.markAsRead` sets `is_read=true`.
- **TC-08 (Generics, Collections, Streams, Reports):** `InMemoryItemRepository`, `? extends` / `? super`, `CampusDataCache` (`PriorityQueue`, `Iterator.remove()`, `TreeMap`, `LinkedHashMap`), `ItemStreamService`, and `ReportService` (`int[][]`, `StringBuilder`, `StringBuffer`) all verified.

### Phase 4 (`Phase4VerificationTest`)
- **TC-09 (Multithreading):** `BackgroundMatcherThread` runs off main thread and blocks duplicate trigger (`secondTrigger=false`); `DashboardStatsTask` completes via `join()`; `NotificationBroker` (`wait()`/`notifyAll()`) processes `5/5` notifications and terminates consumer cleanly; 4 threads write `20` synchronized log lines with `password=[REDACTED]`.
- **TC-10 (File Handling):** CSV export/import preserves embedded quotes and commas; malformed CSV imports `1` valid row and captures `2` errors; missing CSV throws `FileNotFoundException`; `ByteStreamBackupUtil` copies `319` bytes identically; `TokenConfigParser` parses `5` keys; `ReportFileExporter` writes and reads back recovery report.

### Phase 5 & Phase 6A (`Phase5GuiVerificationTest`, `Phase6ADemosVerificationTest`)
- **TC-11 (Swing GUI EDT):** `LoginFrame`, `RegisterFrame`, Student `MainPortalFrame` (email login `aarav@campus.edu`), Admin `MainPortalFrame` (`ADM001` loading `>= 3` MySQL users), `ReportsAnalyticsPanel` table/report `SwingWorker` load, and `.txt` export verified.
- **TC-12 (Phase 6A Demos):** Verified String Pool `==` vs `.intern()`, checked & unchecked exception propagation, `ListIterator` bidirectional update, `Thread` lifecycle states & `synchronized` `10000/10000` counter, `Statement` vs SQLi-safe `PreparedStatement`, and Stream `findFirst()` lazy short-circuiting.

---

## 3. Manual Testing Still Recommended (Interactive GUI)

Automated GUI tests verify EDT construction, navigation, data loading, and report export non-destructively. Perform these manual checks before viva demonstration:
1. Interactive student signup through `RegisterFrame` UI and logging in with the newly created account.
2. Submitting a new Lost/Found item via `ReportItemPanel` and triggering `Run Smart Matching` in `MatchesPanel` via mouse click.
3. Using `JFileChooser` dialogs in `CsvImportExportPanel` and `ReportsAnalyticsPanel` to import a sample CSV and save reports interactively.
4. Submitting a claim via `ClaimsPanel`'s modal dialog as Student and approving/rejecting it via modal dialog as Admin.
