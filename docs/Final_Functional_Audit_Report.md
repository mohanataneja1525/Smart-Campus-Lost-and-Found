# Final Functional & Security Audit Report

**Project:** Smart Campus Lost & Found Management System (25CSE0202 – Programming in Java)  
**Audit Date:** November 25, 2026  
**Environment:** Windows | JDK `26.0.1` (`javac` / `java`) | MySQL Server `8.0.46.0` (`smart_campus_db`) | MySQL Connector/J `9.0.0`

---

## 1. Verification Methodology (Honest Breakdown)

To avoid conflating automated checks with manual interactive clicking, every check in this audit is categorized by how it was actually verified:

1. **Full Code Inspection:** Inspected `Main.java`, `src/models/*`, `src/dao/*`, `src/services/*`, `src/gui/*`, `src/threads/*`, `src/filehandling/*`, `src/database/DBConnection.java`, `sql/schema.sql`, `sql/setup_user.sql`, `build.ps1`, and `run.ps1`.
2. **Application Launch Check (`.\run.ps1`):** Launched `powershell.exe -File run.ps1` against live MySQL; confirmed child `java.exe ... Main` started with `lib/mysql-connector-j-9.0.0.jar` and remained running (`HasExited: False`) without startup/config errors before stopping cleanly.
3. **Automated Backend, Security & Swing EDT Verification:** Executed full compilation (`.\build.ps1`) and all **7** verification runners (`Phase1VerificationTest` through `Phase6ADemosVerificationTest` + `FoundItemSecurityVerificationTest`) after the final audit fixes.
4. **Interactive Mouse/Dialog GUI Actions:** Modal `JFileChooser`, `RegisterFrame` interactive form submission, and mouse-click dialog entry were **not** manually clicked by a human operator inside this automated session (recommended for a quick final manual walkthrough).

---

## 2. Modules Checked

| Module / Area | Verification Method | Status |
|---|---|---|
| Startup & Config (`Main`, `DBConnection`, `run.ps1`, `build.ps1`) | Code inspection + `.\run.ps1` launch + `Phase1VerificationTest` | **Passed** |
| Authentication & RBAC (`LoginFrame`, `RegisterFrame`, `AuthService`, `UserDAO`, `PasswordUtil`) | Code inspection + `Phase3VerificationTest` + `Phase5GuiVerificationTest` | **Passed** |
| Student & Admin Dashboards (`MainPortalFrame`, `DashboardPanel`, `DashboardStatsTask`) | Code inspection + `Phase5GuiVerificationTest` + audit fix | **Passed** |
| Lost & Found Reporting & CRUD (`ReportItemPanel`, `ItemService`, `LostItemDAO`, `FoundItemDAO`) | Code inspection + `Phase2VerificationTest` + `FoundItemSecurityVerificationTest` | **Passed** |
| Limited Public Found Item Policy (`PublicFoundItemView`, `BrowseItemsPanel`, `MatchesPanel`, `CsvImportExportPanel`) | Code inspection + `FoundItemSecurityVerificationTest` | **Passed** |
| Smart Matching (`MatchingService`, `MatchDAO`, `BackgroundMatcherThread`) | Code inspection + `Phase3VerificationTest` + `Phase4VerificationTest` | **Passed** |
| Structured Claim Submission & Admin Side-by-Side Verification (`ClaimsPanel`, `ClaimService`, `ClaimDAO`) | Code inspection + `FoundItemSecurityVerificationTest` | **Passed** |
| Notifications (`NotificationsPanel`, `NotificationDAO`, `NotificationBroker`) | Code inspection + `Phase3VerificationTest` + `Phase4VerificationTest` | **Passed** |
| Reports, Analytics & File I/O (`ReportService`, `CsvHandler`, `ReportFileExporter`, `ByteStreamBackupUtil`, `TokenConfigParser`, `ActivityLogger`) | Code inspection + `Phase4VerificationTest` + `Phase5GuiVerificationTest` | **Passed** |
| Standalone Viva Demos (`src/demos/*`) | Executed via `Phase6ADemosVerificationTest` | **Passed** |

---

## 3. Defects Found & Fixes Applied During Audit

1. **Backend Item Deletion Authorization Gap (`ItemService.java`, `BrowseItemsPanel.java`):**
   - *Root Cause:* `ItemService.deleteLostItem(int)` and `deleteFoundItem(int)` had no role-checking overload, and `BrowseItemsPanel.deleteSelectedItem()` called them directly without passing `currentUser`.
   - *Fix:* Added `ItemService.deleteLostItemAuthorized(User, int)` and `deleteFoundItemAuthorized(User, int)` enforcing `requireAdmin(requester)`, updated `BrowseItemsPanel.deleteSelectedItem()` to call them, and added an automated test confirming Students are blocked with `InvalidClaimException`.
2. **Claiming an Already-Returned Found Item (`BrowseItemsPanel.java`):**
   - *Root Cause:* Selecting a `RETURNED` Found Item in `BrowseItemsPanel` and clicking **Claim Item** opened `ClaimsPanel`'s claim dialog defaulting to a different unreturned item instead of informing the user.
   - *Fix:* Added an explicit check in `BrowseItemsPanel.claimSelectedFoundItem()` when `status == ItemStatus.RETURNED` displaying an informative dialog.
3. **Student Dashboard Smart Match KPI Count Mismatch (`DashboardPanel.java`):**
   - *Root Cause:* Student `DashboardPanel` displayed `matches.size()` (total system matches) while `MatchesPanel` only displays matches linked to the student's own `LostItem`s.
   - *Fix:* Filtered Student `matchCountLbl` to count only matches whose `lostId` belongs to `currentUser.getUserId()`.
4. **Structured Claim Proof Readability & Student Claim Inspection (`ClaimsPanel.java`):**
   - *Root Cause:* Multi-line structured ownership proofs rendered truncated in single-line `JTable` cells, and Students had no detail dialog to review their full submitted answers and Admin review notes.
   - *Fix:* Flattened newline separators (`" | "`) in the `ClaimsPanel` table preview column and added a **View My Claim** button for Students backed by `ClaimService.getClaimByIdForUser(currentUser, claimId)`.

---

## 4. Student Security & Admin Authorization Summary

- **Student Public Found Item View (`PublicFoundItemView`):** Students see only `foundId`, `itemName`, `category`, `approximateLocation`, `foundDate`, and `status`. Confidential `description`, exact room/desk sub-location, `storageLocation`, `handedToSecurity`, and finder ID/contact never reach Student UI components.
- **Backend Service Enforcement:**
  - `ItemService.getAllFoundItemsAuthorized(student)`, `getFoundByIdAuthorized(student, id)`, and `deleteFoundItemAuthorized(student, id)` throw `InvalidClaimException`.
  - `ClaimService.verifyClaim(student, ...)`, `getAdminClaimReviewData(student, ...)`, and `getClaimByIdForUser(otherStudent, ...)` throw `InvalidClaimException`.
  - Self-claims (`foundItem.getUserId() == currentUser.getUserId()`) and duplicate `PENDING` claims are blocked with `InvalidClaimException`.
  - Found Items CSV export/import in `CsvImportExportPanel` is disabled in the UI and gated by `ItemService.requireAdmin(currentUser)` for Students.

---

## 5. Database Safety Confirmation

- Zero tables were dropped, reset, or altered.
- All temporary records created during `Phase2VerificationTest`, `Phase3VerificationTest`, and `FoundItemSecurityVerificationTest` were deleted in `finally` blocks; `FoundItemSecurityVerificationTest` verified `lost_items`, `found_items`, and `claims` record counts matched before and after execution.
- No passwords, hashes, or `db.properties` credentials are exposed in UI, logs (`ActivityLogger` redacts `password`/`secret`/`token`), or reports.

---

## 6. Final Regression & Verification Results (Post-Fix)

All commands executed with **exit code `0`**:

| Check / Suite | Command | Result |
|---|---|---|
| Full Compilation | `.\build.ps1` | **84 Java source files compiled (`out/`)** |
| Phase 1 | `.\run.ps1 -MainClass "demos.Phase1VerificationTest"` | **Passed** (`Live MySQL smart_campus_db connection: true`) |
| Phase 2 | `.\run.ps1 -MainClass "demos.Phase2VerificationTest"` | **PASSED=16, FAILED=0** |
| Phase 3 | `.\run.ps1 -MainClass "demos.Phase3VerificationTest"` | **PASSED=21, FAILED=0** |
| Phase 4 | `.\run.ps1 -MainClass "demos.Phase4VerificationTest"` | **PASSED=11, FAILED=0** |
| Phase 5 | `.\run.ps1 -MainClass "demos.Phase5GuiVerificationTest"` | **PASSED=7, FAILED=0** |
| Phase 6A | `.\run.ps1 -MainClass "demos.Phase6ADemosVerificationTest"` | **PASSED=6, FAILED=0** |
| Security & Claim Audit | `.\run.ps1 -MainClass "demos.FoundItemSecurityVerificationTest"` | **PASSED=17, FAILED=0** |

**Total Assertive Checks (Phases 2–6A + Security Audit):** **78 Passed, 0 Failed**.

---

## 7. Remaining Manual Checks & Screenshots

- **Screenshots:** None captured during this terminal audit.
- **Manual Interactive Walkthrough Recommended Before Viva:** Launch `.\run.ps1` and manually exercise:
  1. Registering a student via `RegisterFrame`.
  2. Reporting a Lost & Found item via `ReportItemPanel`, running Smart Matching in `MatchesPanel`, and submitting the structured `Claim Item` dialog in `ClaimsPanel`.
  3. Logging in as Admin (`ADM001` / `Admin@123`), opening **Review & Verify Claim** in `ClaimsPanel` to approve/reject, and confirming notification delivery in `NotificationsPanel`.
  4. Saving a `.txt` report and exporting/importing a CSV via `JFileChooser`.

---

## 8. Final Project Readiness Assessment

**READY FOR EVALUATION.** All 84 Java source files compile cleanly, live MySQL 8.0 persistence and least-privilege credentials are working, Lectures 1–54 syllabus requirements are implemented and documented, and all 7 automated verification suites pass with 0 failures after the final audit fixes.
