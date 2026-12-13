# Application Flow

This document describes the runtime flows implemented across `Main.java`, `src/gui/`, `src/services/`, `src/threads/`, and `src/dao/`.

---

## 1. Startup, Authentication & Role-Based Routing

```mermaid
flowchart TD
    START([Launch Main.main]) --> LAF[Set System Look & Feel]
    LAF --> EDT[SwingUtilities.invokeLater]
    EDT --> DRV{DBConnection.isDriverAvailable?}
    DRV -- No --> ERR1[Show JDBC Error & Exit]
    DRV -- Yes --> CFG{DBConnection.loadConfig?}
    CFG -- Invalid/Missing --> ERR2[Show db.properties Error & Exit]
    CFG -- OK --> CTX[Initialize AppContext + ShutdownHook]
    CTX --> LOGIN[Show LoginFrame]

    LOGIN -- Click Create Account --> REG[Open RegisterFrame]
    REG -- Submit Valid Student --> HASH[PasswordUtil PBKDF2WithHmacSHA256]
    HASH --> UDAO[UserDAO.registerUser]
    UDAO --> LOGIN

    LOGIN -- Sign In --> AUTH[AuthService.login via SwingWorker]
    AUTH -- Invalid --> ERR3[Show UserNotFoundException Dialog]
    AUTH -- Valid --> ROLE{user.canVerifyClaims?}
    ROLE -- false --> STU[MainPortalFrame: Student Dashboard]
    ROLE -- true --> ADM[MainPortalFrame: Admin Verification Portal]
```

---

## 2. Student & Admin End-to-End Lost/Found, Matching & Claim Flow

```mermaid
sequenceDiagram
    actor S1 as Student (Owner)
    actor S2 as Student (Finder)
    participant UI as Swing Portal (MainPortalFrame)
    participant SVC as ItemService & MatchingService
    participant CLM as ClaimService
    participant DB as MySQL (smart_campus_db)
    actor ADM as Admin

    S1->>UI: Report Lost Item (ReportItemPanel)
    UI->>SVC: reportLostItem(LostItem)
    SVC->>DB: INSERT INTO lost_items (status=OPEN)

    S2->>UI: Report Found Item (ReportItemPanel)
    UI->>SVC: reportFoundItem(FoundItem)
    SVC->>DB: INSERT INTO found_items (status=AVAILABLE)

    S1->>UI: Click Run Smart Matching (MatchesPanel)
    UI->>SVC: BackgroundMatcherThread -> runFullMatching()
    SVC->>DB: Score pairs (Cat 30 + Name 25 + Loc 25 + Date 20)
    SVC->>DB: Save matches (>=30%) & set MATCHED if >=50%
    Note over UI,SVC: Match score is advisory only; status is NEVER RETURNED here

    S1->>UI: Submit Ownership Claim (ClaimsPanel)
    UI->>CLM: submitClaim(student, lostId, foundId, proof)
    CLM->>DB: INSERT INTO claims (status=PENDING)
    CLM->>DB: INSERT INTO notifications (notify Finder if different)

    ADM->>UI: Review Pending Claims (DashboardPanel / ClaimsPanel)
    ADM->>CLM: verifyClaim(admin, claimId, approve=true/false, notes)
    alt Approved by Admin
        CLM->>DB: UPDATE claims SET status=APPROVED
        CLM->>DB: UPDATE found_items & lost_items SET status=RETURNED
        CLM->>DB: UPDATE matches SET admin_reviewed=TRUE
        CLM->>DB: INSERT INTO notifications (Claim APPROVED)
    else Rejected by Admin
        CLM->>DB: UPDATE claims SET status=REJECTED
        CLM->>DB: INSERT INTO notifications (Claim REJECTED)
    end
```

---

## 3. Notification & Analytics Workflows

- **Notifications (`NotificationsPanel` & `MainPortalFrame`):**
  - On portal load and after claim actions, `MainPortalFrame.refreshUnreadBadge()` queries `ClaimService.getUnreadNotifications(userId)` via `SwingWorker` and updates the sidebar label (`Notifications (N)`).
  - Inside `NotificationsPanel`, users view `READ`/`UNREAD` alerts and mark selected or all notifications as read (`NotificationDAO.markAsRead` / `markAllAsRead`).
  - `AppContext` also starts `NotificationConsumerThread` backed by `NotificationBroker` (`wait()`/`notifyAll()`) for asynchronous queued notifications.
- **Reports & CSV (`ReportsAnalyticsPanel` & `CsvImportExportPanel`):**
  - `ReportsAnalyticsPanel` computes the 2D `int[][]` category-status matrix and `StringBuilder` recovery report off the EDT and exports `.txt` reports through `ReportFileExporter`.
  - `CsvImportExportPanel` uses `JFileChooser` + `CsvHandler` to export `LostItem`/`FoundItem` lists or import validated CSV rows into `ItemService` while displaying any row-level parse errors.
