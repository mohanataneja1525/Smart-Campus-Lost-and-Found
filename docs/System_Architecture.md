# System Architecture

The **Smart Campus Lost & Found Management System** follows a layered Core Java architecture separating Swing presentation, business services, caching/generics, concurrency, file I/O, data access (JDBC DAOs), and MySQL persistence.

---

## 1. Layered Architecture Diagram

```mermaid
flowchart TD
    UI["Presentation Layer (src/gui/ + src/Main.java)<br/>LoginFrame, RegisterFrame, MainPortalFrame,<br/>DashboardPanel, ReportItemPanel, BrowseItemsPanel,<br/>MatchesPanel, ClaimsPanel, NotificationsPanel,<br/>ReportsAnalyticsPanel, CsvImportExportPanel"]

    CTX["AppContext & UiTheme (SwingWorker EDT Async)"]

    SRV["Service Layer (src/services/)<br/>AuthService, ItemService, MatchingService,<br/>ClaimService, ItemStreamService, ReportService"]

    SUP["Supporting Core Layers<br/>collections/CampusDataCache | generics/ServiceResponse & Repository<br/>threads/ThreadCoordinator & NotificationBroker<br/>filehandling/CsvHandler, ReportFileExporter, ActivityLogger, ByteStreamBackupUtil, TokenConfigParser<br/>utilities/PasswordUtil & ValidationUtil | exceptions/*"]

    DAO["DAO Layer (src/dao/)<br/>BaseDAO, UserDAO, LostItemDAO, FoundItemDAO,<br/>MatchDAO, ClaimDAO, NotificationDAO"]

    DB["Database Layer (src/database/DBConnection.java)<br/>Reads db.properties + MySQL Connector/J 9.0.0"]

    MYSQL[("MySQL 8.0: smart_campus_db<br/>users, lost_items, found_items,<br/>matches, claims, notifications")]

    UI --> CTX
    CTX --> SRV
    CTX --> SUP
    SRV --> SUP
    SRV --> DAO
    DAO --> DB
    DB --> MYSQL
```

---

## 2. Package Responsibilities & Interactions

| Package | Responsibility | Key Classes |
|---|---|---|
| `default` | Swing entry point, Look & Feel, config check, shutdown hook | `Main` |
| `gui` | Desktop Swing UI, reusable styling/async `SwingWorker` helpers, shared context | `AppContext`, `UiTheme`, `LoginFrame`, `RegisterFrame`, `MainPortalFrame`, `*Panel` |
| `services` | Business rules, RBAC enforcement, 100-point scoring, Streams, 2D analytics | `AuthService`, `ItemService`, `MatchingService`, `ClaimService`, `ItemStreamService`, `ReportService` |
| `collections` | In-memory cache, indices, FIFO claim queue, `PriorityQueue` matches, activity deque | `CampusDataCache` |
| `generics` | Type-safe generic responses, bounded repository contract, wildcard helpers | `ServiceResponse<T>`, `Repository<T>`, `InMemoryItemRepository<T>`, `GenericCollectionUtils` |
| `threads` | Background matching, async dashboard loading, Producer-Consumer (`wait`/`notifyAll`) | `ThreadCoordinator`, `BackgroundMatcherThread`, `DashboardStatsTask`, `NotificationBroker`, `NotificationProducerTask`, `NotificationConsumerThread` |
| `filehandling` | Character & byte streams, CSV I/O, `StreamTokenizer`, report export, audit log | `CsvHandler`, `ReportFileExporter`, `ByteStreamBackupUtil`, `TokenConfigParser`, `ActivityLogger` |
| `dao` | JDBC CRUD via `PreparedStatement` and `try-with-resources` | `BaseDAO`, `UserDAO`, `LostItemDAO`, `FoundItemDAO`, `MatchDAO`, `ClaimDAO`, `NotificationDAO` |
| `database` | External `db.properties` loading and `DriverManager` connections | `DBConnection` |
| `models` | Domain entities, interfaces, enums, `Comparable` natural ordering | `User`, `Student`, `Admin`, `CampusItem`, `LostItem`, `FoundItem`, `MatchResult`, `Claim`, `Notification` |
| `exceptions` | Domain-specific checked exceptions | `InvalidItemException`, `UserNotFoundException`, `DuplicateReportException`, `InvalidClaimException`, `DatabaseException` |
| `utilities` | Salted `PBKDF2WithHmacSHA256` hashing and input validation | `PasswordUtil`, `ValidationUtil` |
| `demos` | Phase 1–6A verification suites and standalone viva syllabus demos | `Phase1VerificationTest`..`Phase6ADemosVerificationTest`, 6 `*Demo` classes |

---

## 3. Key Architectural Rules Enforced

1. **No SQL in GUI:** All Swing screens communicate only with services/DAOs via `AppContext`; `ResultSet` and SQL live strictly in `src/dao/`.
2. **EDT Thread Safety:** Long-running database/file tasks run in `SwingWorker` (`UiTheme.runAsync`), `DashboardStatsTask` (`SwingUtilities.invokeLater`), or `BackgroundMatcherThread`.
3. **Advisory Matching Only:** `MatchingService` never sets `status = RETURNED`; only `ClaimService.verifyClaim(...)` executed by an `Admin` (`canVerifyClaims() == true`) transitions items to `RETURNED`.
4. **Externalized Credentials:** `DBConnection` reads `db.properties` at runtime and never stores credentials in source code.
