# System Architecture

The **Smart Campus Lost & Found Management System (Console Edition)** follows a layered Core Java architecture separating terminal presentation (`ConsoleApp`), business services, in-memory collections/generics, concurrency, file handling utilities, and file-backed DAOs (`data/store/*.dat`).

*(Legacy Swing + MySQL prototype files are archived in `backup_swing_mysql/` and `sql/` and are not used at runtime.)*

---

## 1. Layered Architecture Diagram

```mermaid
flowchart TD
    UI["Presentation Layer (src/Main.java + src/console/ConsoleApp.java)<br/>Menu-driven Scanner CLI (Options 0-12 & Admin 0-6)"]

    SRV["Service Layer (src/services/)<br/>AuthService, ItemService, MatchingService,<br/>ClaimService, ItemStreamService, ReportService"]

    SUP["Supporting Core Layers<br/>collections/CampusDataCache | generics/ServiceResponse & Repository<br/>threads/ThreadCoordinator, BackgroundMatcherThread, DashboardStatsTask, NotificationBroker<br/>filehandling/CsvHandler, ReportFileExporter, ActivityLogger, ByteStreamBackupUtil, TokenConfigParser<br/>utilities/PasswordUtil & ValidationUtil | exceptions/*"]

    DAO["DAO Layer (src/dao/)<br/>BaseDAO, UserDAO, LostItemDAO, FoundItemDAO,<br/>MatchDAO, ClaimDAO, NotificationDAO"]

    STORE[("Local UTF-8 File Store (data/store/*.dat)<br/>users.dat, lost_items.dat, found_items.dat,<br/>matches.dat, claims.dat, notifications.dat")]

    UI --> SRV
    UI --> SUP
    SRV --> SUP
    SRV --> DAO
    DAO --> STORE
```

---

## 2. Package Responsibilities & Interactions

| Package | Responsibility | Key Classes |
|---|---|---|
| *(default)* | Terminal entry point (`Scanner` + `try-with-resources`) | `Main` |
| `console` | Menu-driven console interface, role-based routing, prompt validation | `ConsoleApp` |
| `services` | Business rules, RBAC enforcement, 100-pt scoring, Streams, 2D analytics | `AuthService`, `ItemService`, `MatchingService`, `ClaimService`, `ItemStreamService`, `ReportService` |
| `collections` | In-memory cache, $O(1)$ ID maps, FIFO claim queue, `PriorityQueue` matches, activity deque | `CampusDataCache` |
| `generics` | Type-safe generic responses, bounded repository contract, wildcard helpers | `ServiceResponse<T>`, `Repository<T>`, `InMemoryItemRepository<T>`, `GenericCollectionUtils` |
| `threads` | Background matching, async dashboard loading, Producer-Consumer (`wait`/`notifyAll`) | `ThreadCoordinator`, `BackgroundMatcherThread`, `DashboardStatsTask`, `NotificationBroker`, `NotificationProducerTask`, `NotificationConsumerThread` |
| `filehandling` | Character & byte streams, CSV I/O, `StreamTokenizer`, report export, byte backup, audit log | `CsvHandler`, `ReportFileExporter`, `ByteStreamBackupUtil`, `TokenConfigParser`, `ActivityLogger` |
| `dao` | Synchronized `ArrayList` + escaped pipe-delimited UTF-8 `.dat` file persistence | `BaseDAO`, `UserDAO`, `LostItemDAO`, `FoundItemDAO`, `MatchDAO`, `ClaimDAO`, `NotificationDAO` |
| `models` | Domain entities, interfaces, enums, `PublicFoundItemView`, `Comparable` natural ordering | `User`, `Student`, `Admin`, `CampusItem`, `LostItem`, `FoundItem`, `PublicFoundItemView`, `MatchResult`, `Claim`, `ClaimOwnershipDetails`, `AdminClaimReviewData`, `Notification` |
| `exceptions` | Domain-specific checked exceptions | `InvalidItemException`, `UserNotFoundException`, `DuplicateReportException`, `InvalidClaimException`, `StorageException` |
| `utilities` | Salted `PBKDF2WithHmacSHA256` hashing and strict input validation | `PasswordUtil`, `ValidationUtil` |
| `demos` | Automated verification suites and standalone Java concept demos | `Phase1VerificationTest`, `Phase6ADemosVerificationTest`, `ConsoleAppVerificationTest`, `ComprehensiveVerificationTest`, 5 `*Demo` classes |

---

## 3. Key Architectural Rules Enforced

1. **No Persistence Logic in Console UI:** `ConsoleApp` delegates business rules and persistence through services and DAOs; all `.dat` serialization lives inside `src/dao/`.
2. **Limited Public Information Policy:** Student Found-item queries go through `ItemService.getPublicFoundItems()` returning `PublicFoundItemView` (stripping confidential descriptions, storage desk, exact room, and finder ID).
3. **Advisory Matching Only:** `MatchingService` never sets `status = RETURNED`; only `ClaimService.verifyClaim(...)` executed by an `Admin` (`canVerifyClaims() == true`) transitions items to `RETURNED` and auto-closes competing `PENDING` claims.
4. **Thread Safety & Resource Management:** DAOs and `CampusDataCache` synchronize state access; all streams use `try-with-resources`; `ThreadCoordinator` shuts down background workers cleanly on exit.
