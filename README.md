# Smart Campus Lost & Found Management System (Console Edition)

A **Core Java terminal/console-based application** built for **25CSE0202 – Programming in Java** demonstrating OOP, Exception Handling, Collections, File Persistence, Multithreading, Lambda Expressions & Stream API, and Generics — **with zero external runtime JARs or database server dependencies**.

> *(Note: An earlier Swing + MySQL prototype is archived in `backup_swing_mysql/` and `sql/`. The active project in `src/` is a standalone Core Java Console + File Persistence application.)*

---

## 1. Project Overview & Objectives

University students regularly lose wallets, ID cards, electronics, chargers, books, and keys across campus. Informal chat groups and disconnected physical desk logs make searching and ownership verification slow and error-prone.

**Objectives:**
1. Provide role-based registration and authentication (`Student`, `Admin`) using salted `PBKDF2WithHmacSHA256` password hashing.
2. Persist Lost, Found, Match, Claim, and Notification records in UTF-8 local files (`data/store/*.dat`) using `BaseDAO` and `try-with-resources`.
3. Protect Found items with a **Limited Public Information Policy** (`PublicFoundItemView`) so students cannot view confidential descriptions, storage locations, or finder IDs.
4. Compute advisory 100-point candidate matches (`MatchingService`, `BackgroundMatcherThread`).
5. Enforce **compulsory Admin verification** on structured ownership claims (`ClaimService`) before items transition to `RETURNED`.
6. Provide read/unread notifications, 2D category-status analytics, `.txt` report export, CSV import/export, and byte-stream backups.

---

## 2. Core Features & Functionalities

1. **Menu-Driven Console UI (`Main`, `ConsoleApp`):** `Scanner`-driven terminal menus (Options `0–12`) and Admin sub-menu (Options `0–6`) with EOF-safe loop handling.
2. **Student Registration & Role-Based Login (`AuthService`, `PasswordUtil`, `ValidationUtil`):** Validates university ID, email, phone, and password; verifies salted `PBKDF2WithHmacSHA256` hashes via constant-time `MessageDigest.isEqual()`.
3. **Lost & Found Reporting (`ItemService`, `LostItemDAO`, `FoundItemDAO`):** Validates item fields and dates, prevents duplicate active reports (`DuplicateReportException`), and persists records to `data/store/*.dat`.
4. **Limited Public Information Policy (`PublicFoundItemView`):** Student-facing Found item search and match views expose only `foundId`, `itemName`, `category`, approximate area, `foundDate`, and `status`.
5. **100-Point Smart Matching (`MatchingService`, `BackgroundMatcherThread`):** Scores Category (`30`) + Item Name (`25`) + Location (`25`) + Date Proximity (`20`). Sets `MATCHED` for scores $\ge 50\%$ (advisory only; never `RETURNED`).
6. **Structured Claim Submission & Admin Verification (`ClaimService`, `ClaimOwnershipDetails`, `AdminClaimReviewData`):** Students answer a 6-field ownership questionnaire (`PENDING`); blocks self-claims, duplicate `PENDING` claims, and foreign `LostItem` links. Admins inspect confidential Found details side-by-side with claimant answers to `APPROVE` (`RETURNED` + auto-close competing `PENDING` claims) or `REJECT`.
7. **Notifications, Analytics, CSV & Byte-Stream Backup:**
   - Unread notification counter and mark-as-read (`NotificationDAO`, `NotificationBroker` Producer-Consumer).
   - 2D `int[][]` category-status matrix and `.txt` report export (`ReportService`, `ReportFileExporter`).
   - CSV import/export with quoted-field parsing and row-level error reporting (`CsvHandler`).
   - Async live dashboard (`DashboardStatsTask`) and byte-for-byte `.dat` backup (`ByteStreamBackupUtil`).

---

## 3. Technologies Used

- **Language:** Java (Core JDK — compiled and verified on local JDK `javac` / `java`, UTF-8)
- **Security:** `javax.crypto.SecretKeyFactory` (`PBKDF2WithHmacSHA256`), `java.security.SecureRandom`, `MessageDigest.isEqual`
- **Persistence & I/O:** `java.io` (`BufferedReader`, `BufferedWriter`, `FileReader`, `FileWriter`, `FileInputStream`, `FileOutputStream`, `StreamTokenizer`)
- **Concurrency:** `Thread`, `Runnable`, `synchronized`, `volatile`, `wait()` / `notifyAll()`, `join()`, `interrupt()`
- **Data Structures & Functional APIs:** `java.util` Collections (`ArrayList`, `LinkedList`, `HashMap`, `LinkedHashMap`, `TreeMap`, `HashSet`, `LinkedHashSet`, `TreeSet`, `Queue`, `Deque`, `PriorityQueue`), `java.util.stream`, Lambdas, Generics
- **External Dependencies:** None required at compile time or runtime for the active console application (`build.ps1` compiles with zero external JARs).

---

## 4. Architecture & Data Flow

```
Main.java (Scanner)
   └── console.ConsoleApp (Menus, RBAC routing, input prompts)
          ├── services.* (AuthService, ItemService, MatchingService, ClaimService, ItemStreamService, ReportService)
          │      ├── collections.CampusDataCache (In-memory indices, FIFO queue, PriorityQueue, Deque)
          │      ├── generics.* (ServiceResponse<T>, Repository<T>, InMemoryItemRepository<T>, GenericCollectionUtils)
          │      ├── threads.* (ThreadCoordinator, BackgroundMatcherThread, DashboardStatsTask, NotificationBroker)
          │      └── dao.* (BaseDAO -> UserDAO, LostItemDAO, FoundItemDAO, MatchDAO, ClaimDAO, NotificationDAO)
          │             └── data/store/*.dat (Escaped pipe-delimited UTF-8 files)
          └── filehandling.* (CsvHandler, ReportFileExporter, ByteStreamBackupUtil, TokenConfigParser, ActivityLogger)
```

**Data Flow Summary:**
1. `Main` opens `Scanner(System.in)` via `try-with-resources` and starts `ConsoleApp.run()`.
2. `ConsoleApp` routes commands to service classes (`AuthService`, `ItemService`, `MatchingService`, `ClaimService`, `ItemStreamService`, `ReportService`).
3. Services enforce validation/RBAC rules, update `CampusDataCache`, and delegate persistence to `dao.*` classes extending `BaseDAO`.
4. Each DAO synchronizes an in-memory `ArrayList` with its `data/store/*.dat` file using `try-with-resources`, automatically seeding demo records if the `.dat` file does not yet exist.
5. `ActivityLogger` appends sanitized, password-redacted audit entries to `data/logs/campus_activity.log`.

---

## 5. Major Modules & Responsibilities

| Package | Key Classes | Responsibility |
|---|---|---|
| *(default)* | `Main` | Terminal entry point |
| `console` | `ConsoleApp` | Menu-driven CLI, input prompts, Student & Admin workflows |
| `models` | `User`, `Student`, `Admin`, `CampusItem`, `LostItem`, `FoundItem`, `PublicFoundItemView`, `Claim`, `ClaimOwnershipDetails`, `AdminClaimReviewData`, `MatchResult`, `Notification`, enums & interfaces | Domain entities, OOP hierarchy, `Comparable`, `Searchable`, `Reportable`, `Verifiable` |
| `exceptions` | `InvalidItemException`, `UserNotFoundException`, `DuplicateReportException`, `InvalidClaimException`, `StorageException` | Custom checked domain exceptions |
| `dao` | `BaseDAO`, `UserDAO`, `LostItemDAO`, `FoundItemDAO`, `MatchDAO`, `ClaimDAO`, `NotificationDAO` | Escaped UTF-8 `.dat` file persistence and CRUD |
| `services` | `AuthService`, `ItemService`, `MatchingService`, `ClaimService`, `ItemStreamService`, `ReportService` | Business rules, RBAC, 100-pt matching, Stream pipelines, 2D analytics |
| `collections` | `CampusDataCache` | Centralized `Map`/`Set`/`Queue`/`Deque`/`PriorityQueue` cache & `Collections` utilities |
| `generics` | `Repository<T>`, `InMemoryItemRepository<T>`, `ServiceResponse<T>`, `GenericCollectionUtils` | Type-safe generic contracts, wrappers, and bounded wildcards (`? extends`, `? super`) |
| `threads` | `ThreadCoordinator`, `BackgroundMatcherThread`, `DashboardStatsTask`, `NotificationBroker`, `NotificationProducerTask`, `NotificationConsumerThread` | Background matching, async stats loading, `wait()`/`notifyAll()` Producer-Consumer |
| `filehandling` | `CsvHandler`, `ReportFileExporter`, `ByteStreamBackupUtil`, `TokenConfigParser`, `ActivityLogger` | CSV I/O, `.txt` report export, byte-stream backup, `StreamTokenizer`, audit logging |
| `utilities` | `PasswordUtil`, `ValidationUtil` | Salted `PBKDF2WithHmacSHA256` hashing and strict input validation |
| `demos` | `ComprehensiveVerificationTest`, `ConsoleAppVerificationTest`, `Phase1VerificationTest`, `Phase6ADemosVerificationTest`, 5 `*Demo` classes | Automated verification suites and standalone Java concept demos |

---

## 6. OOP, Collections & File Handling Highlights

- **OOP:** Abstract `User` (`Student`, `Admin`), abstract `CampusItem` (`LostItem`, `FoundItem`), abstract `BaseDAO`; interfaces `Searchable`, `Reportable`, `Verifiable`, `Repository<T>`, `Comparable<T>`; method overloading (`CampusItem.matchesKeyword`, `MatchingService.calculateScore`); method overriding and runtime polymorphism (`User[]`, `CampusItem[]`).
- **Collections (`CampusDataCache` & DAOs):** `ArrayList` (ordered DAO/cache lists), `HashMap` ($O(1)$ ID lookup), `HashSet` (deduplication & Jaccard token overlap), `LinkedHashSet` (insertion-ordered categories), `TreeSet` (sorted locations), `TreeMap` (sorted category frequencies), `LinkedHashMap` (ordered dashboard metrics), `Queue<Claim>` (`LinkedList`), `Deque<String>` (`ArrayDeque` bounded activity log), `PriorityQueue<MatchResult>` (highest score first), and `Iterator.remove()`.
- **File Handling (vs. Legacy MySQL):** Uses pure Core Java `FileReader`/`FileWriter`/`BufferedReader`/`BufferedWriter` in `BaseDAO` (storing `data/store/*.dat`) so the application runs immediately with zero external MySQL setup. Legacy SQL scripts remain in `sql/` (`schema.sql`, `setup_user.sql`) alongside `backup_swing_mysql/` for reference only.

---

## 7. Build, Execution & Testing Instructions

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

### Run Automated Verification Suites
```powershell
.\run.ps1 -MainClass "demos.Phase1VerificationTest"
.\run.ps1 -MainClass "demos.Phase6ADemosVerificationTest"
.\run.ps1 -MainClass "demos.ConsoleAppVerificationTest"
.\run.ps1 -MainClass "demos.ComprehensiveVerificationTest"
```

**Latest Verified Test Results (66 Java source files compiled with exit code `0`):**
- `demos.Phase1VerificationTest`: **PASSED=9, FAILED=0**
- `demos.Phase6ADemosVerificationTest`: **PASSED=5, FAILED=0**
- `demos.ConsoleAppVerificationTest`: **PASSED=13, FAILED=0**
- `demos.ComprehensiveVerificationTest`: **PASSED=23, FAILED=0**
- **Total:** **50/50 automated assertions passing** across isolated temporary file stores (zero side effects on `data/store/`).

### Individual Standalone Concept Demos (`src/demos/`)
- `demos.StringPoolAndImmutabilityDemo`
- `demos.ExceptionPropagationDemo`
- `demos.ListIteratorDemo`
- `demos.ThreadLifecycleAndRaceDemo`
- `demos.StreamLazyEvaluationDemo`

---

## 8. Known Limitations

1. **Single-Process Local File Persistence:** Data is stored in local UTF-8 `.dat` files (`data/store/*.dat`) rather than a multi-user networked RDBMS, so concurrent multi-JVM writes to the same files are not supported.
2. **Rule-Based Text Matching Only:** `MatchingService` scores category, name, description, location, and date proximity using token overlap and substring rules (no image matching or phonetic spell-correction).
3. **No Self-Service Admin Sign-Up:** Public registration creates `STUDENT` accounts only; `ADMIN` accounts are seeded or created via `AuthService.registerAdmin(...)`.
4. **Console-Only UI:** Designed strictly for terminal interaction via `Scanner` (`System.in` / `System.out`).
5. **Fixed Matching Weights at Runtime:** `TokenConfigParser` parses key-value rule files (`StreamTokenizer`), while `MatchingService` uses fixed compile-time weights (`30/25/25/20`) for deterministic scoring.

---

## 9. Further Documentation

- [docs/VIVA_GUIDE.md](docs/VIVA_GUIDE.md) — Complete viva preparation guide with 45 Q&As, class/method walkthroughs, and bug-fix explanations.
- [docs/System_Architecture.md](docs/System_Architecture.md) — Layered architecture diagram and package responsibilities.
- [docs/Application_Flow.md](docs/Application_Flow.md) — Startup, Student, and Admin end-to-end workflows.
- [docs/UML_Class_Diagram.md](docs/UML_Class_Diagram.md) — Domain model, DAO, service, and console wiring diagrams.
- [docs/Test_Cases.md](docs/Test_Cases.md) — Automated verification suite breakdown.
- [FINAL_EVALUATION_AUDIT.md](FINAL_EVALUATION_AUDIT.md) — Full 25-mark university rubric evaluation report.
