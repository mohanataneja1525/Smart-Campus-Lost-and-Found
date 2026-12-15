# Application Flow

This document describes the runtime flows implemented across `Main.java`, `src/console/ConsoleApp.java`, `src/services/`, `src/threads/`, and `src/dao/`.

---

## 1. Startup, Authentication & Role-Based Routing

```mermaid
flowchart TD
    START([Launch Main.main]) --> SCAN[Open Scanner System.in via try-with-resources]
    SCAN --> APP[Initialize ConsoleApp + DAOs load data/store/*.dat]
    APP --> CACHE[Sync CampusDataCache + Start NotificationConsumerThread]
    CACHE --> MENU[Display Main Menu Options 0-12]

    MENU -- Option 1 --> REG[Student Registration]
    REG --> VAL[ValidationUtil + PBKDF2WithHmacSHA256]
    VAL --> UDAO[UserDAO.registerUser -> users.dat]
    UDAO --> MENU

    MENU -- Option 2 --> AUTH[AuthService.login]
    AUTH -- Invalid --> ERR[Show UserNotFoundException message]
    AUTH -- Valid --> ROLE{user.canVerifyClaims?}
    ROLE -- false --> STU[Student Session: Options 3-9, 11]
    ROLE -- true --> ADM[Admin Session: Main Options + Option 10 Admin Menu 0-6]
```

---

## 2. Student & Admin End-to-End Lost/Found, Matching & Claim Flow

```mermaid
sequenceDiagram
    actor S1 as Student (Owner)
    actor S2 as Student (Finder)
    participant CLI as ConsoleApp
    participant SVC as ItemService & MatchingService
    participant CLM as ClaimService
    participant STORE as File DAOs (data/store/*.dat)
    actor ADM as Admin

    S1->>CLI: Option 3 - Report Lost Item
    CLI->>SVC: reportLostItem(LostItem)
    SVC->>STORE: LostItemDAO.insert (status=OPEN)

    S2->>CLI: Option 4 - Report Found Item
    CLI->>SVC: reportFoundItem(FoundItem)
    SVC->>STORE: FoundItemDAO.insert (status=AVAILABLE)

    S1->>CLI: Option 5 - Browse Found Items
    CLI->>SVC: getPublicFoundItems() -> PublicFoundItemView
    Note over CLI,SVC: Hides description, storageLocation, exact room, finderId

    S1->>CLI: Option 8 - Find Potential Matches
    CLI->>SVC: BackgroundMatcherThread -> runFullMatching()
    SVC->>STORE: Score pairs (Cat 30 + Name 25 + Loc 25 + Date 20)
    SVC->>STORE: Save matches (>=30%) & set MATCHED if >=50%
    Note over CLI,SVC: Match score is advisory only; status is NEVER RETURNED here

    S1->>CLI: Option 9 - Submit Ownership Claim
    CLI->>CLM: submitStructuredClaim(student, lostId, foundId, details)
    CLM->>STORE: ClaimDAO.insert (status=PENDING)
    CLM->>STORE: NotificationDAO.insert (notify Finder if different)

    ADM->>CLI: Option 10 -> 1 - Review Pending Claims
    CLI->>CLM: getAdminClaimReviewData(admin, claimId)
    ADM->>CLM: verifyClaim(admin, claimId, approve=true/false, notes)
    alt Approved by Admin
        CLM->>STORE: Claim -> APPROVED, FoundItem & LostItem -> RETURNED
        CLM->>STORE: Auto-reject competing PENDING claims on same FoundItem
        CLM->>STORE: NotificationDAO.insert (Claim APPROVED)
    else Rejected by Admin
        CLM->>STORE: Claim -> REJECTED (FoundItem remains available)
        CLM->>STORE: NotificationDAO.insert (Claim REJECTED)
    end
```

---

## 3. Notification, Analytics, CSV & Backup Workflows

- **Notifications (`ConsoleApp.handleNotifications`):**
  - Main menu displays the live unread count (`ClaimService.getUnreadNotifications`).
  - Option `11` lists all notifications (`NotificationDAO.findByUserId`) and supports marking all as read (`markAllAsRead`).
  - `ThreadCoordinator` starts `NotificationConsumerThread` backed by `NotificationBroker` (`wait()`/`notifyAll()`) for asynchronous queued notifications.
- **Reports, CSV & Dashboard Backup (Admin Menu Options `4`, `5`, `6`):**
  - Option `4` computes the 2D `int[][]` category-status matrix and formatted `StringBuilder` recovery report (`ReportService`) and optionally exports `.txt` via `ReportFileExporter`.
  - Option `5` exports/imports `LostItem` and `FoundItem` CSV files through `CsvHandler`.
  - Option `6` launches `DashboardStatsTask` asynchronously, prints `CampusDataCache` metrics (`LinkedHashMap`, `TreeMap`, `TreeSet`, `PriorityQueue`), and optionally backs up `.dat` files byte-for-byte via `ByteStreamBackupUtil`.
