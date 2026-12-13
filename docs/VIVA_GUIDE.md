# Viva Preparation Guide — Smart Campus Lost & Found Management System (Console Edition)

**Course:** 25CSE0202 – Programming in Java  
**Architecture:** Pure Core Java Terminal/Console Application (Java Collections + Local File Persistence; zero external database or GUI libraries)

---

## 1. Project Overview & Why It Is Terminal-Based

University students often lose wallets, ID cards, earbuds, chargers, books, and keys on campus. This application centralizes lost-and-found reporting, calculates potential matches using a transparent 100-point algorithm, and enforces **compulsory Admin verification** before ownership is confirmed.

**Why Terminal-Based:**
- Focuses 100% on **Core Java fundamentals** (`Scanner`, OOP, Exceptions, Collections, Streams, Generics, Multithreading, File Handling) without GUI/database setup overhead.
- Runs anywhere with just a JDK (`javac` / `java`) — zero external JARs or running DB servers required during viva.
- Easy to demonstrate live step-by-step in front of an evaluator.

---

## 2. Java Concepts Used (Mapped to Code)

- **OOP (`src/models/`):** Encapsulation (`private` fields + getters/setters), inheritance (`Student` & `Admin` extend abstract `User`; `LostItem` & `FoundItem` extend abstract `CampusItem`), method overriding (`getDashboardTitle()`, `canVerifyClaims()`, `generateSummary()`), method overloading (`CampusItem.matchesKeyword()`, `MatchingService.calculateScore()`), runtime polymorphism, interfaces (`Searchable`, `Reportable`, `Verifiable`, `Repository<T>`), `this` and `static`.
- **Strings, 2D Arrays & Wrappers:** String methods (`trim()`, `toLowerCase()`, `equalsIgnoreCase()`, `contains()`, `substring()`, `split()`), `StringBuilder` (reports & score breakdown), `StringBuffer` (thread-safe logs), `int[][]` matrix (`ReportService`), wrappers (`Integer`, `Double`, `Boolean` in `MatchResult`).
- **Exception Handling (`src/exceptions/`, `ValidationUtil`):** Custom checked exceptions (`InvalidItemException`, `UserNotFoundException`, `DuplicateReportException`, `InvalidClaimException`, `StorageException`), `try-catch-finally`, multi-catch, `throw` and `throws`.
- **Collections (`src/collections/CampusDataCache.java`, `src/dao/`):** `ArrayList`, `LinkedList`, `HashSet`, `LinkedHashSet`, `TreeSet`, `HashMap`, `LinkedHashMap`, `TreeMap`, `Queue`, `Deque`, `PriorityQueue`, `Iterator.remove()`, `Comparable`, `Comparator`, `Collections.sort/reverse/frequency/max`.
- **Lambdas & Streams (`src/services/ItemStreamService.java`):** `@FunctionalInterface ItemFilterRule<T>`, method references, `filter()`, `map()`, `sorted()`, `distinct()`, `skip()`, `limit()`, `Collectors.groupingBy()`.
- **Generics (`src/generics/`):** `ServiceResponse<T>`, `Repository<T extends CampusItem>`, `InMemoryItemRepository<T>`, `? extends CampusItem`, `? super LostItem`.
- **Multithreading (`src/threads/`):** `BackgroundMatcherThread extends Thread`, `NotificationConsumerThread extends Thread`, `DashboardStatsTask implements Runnable`, `NotificationProducerTask implements Runnable`, `synchronized`, `volatile`, `wait()`/`notifyAll()` Producer-Consumer in `NotificationBroker`, `join()`, `interrupt()`.
- **File Handling (`src/dao/`, `src/filehandling/`):** `FileReader`, `FileWriter`, `BufferedReader`, `BufferedWriter`, `FileInputStream`, `FileOutputStream`, `StreamTokenizer`, CSV import/export (`CsvHandler`), formatted report export (`ReportFileExporter`), activity logging (`ActivityLogger`), `try-with-resources`.

---

## 3. Application Workflow & Privacy Policy

1. **Register / Login (`1`, `2`):** Students register (`PBKDF2WithHmacSHA256` salted password hash) or log in (`25CSE001 / Student@123`). Admins log in with `ADM001 / Admin@123`.
2. **Report Lost / Found (`3`, `4`):** Validated inputs (`ValidationUtil`) save records to `ArrayList` and persist them in `data/store/*.dat` across restarts.
3. **Limited Public Found Item Policy (`5`):** Students viewing Found items receive `PublicFoundItemView` ONLY (`ID`, `Name`, `Category`, `Approximate Area`, `Date`, `Status`). Confidential descriptions, contents, exact room/desk locations, storage desk, and finder IDs are **hidden**.
4. **Smart Matching (`8`):** `BackgroundMatcherThread` executes `MatchingService` (`Category: 30` + `Name: 25` + `Location: 25` + `Date: 20 = 100`). Students only see matches for their own Lost items without secret Found descriptions.
5. **Claim Submission (`9`):** Students answer an ownership verification questionnaire (Colour, Brand, Distinctive Features, Contents, Date/Place Lost, Additional Proof). Claims start as `PENDING`. Self-claims and duplicate `PENDING` claims are blocked.
6. **Admin Verification (`10`):** Admin inspects **Complete Confidential Found Item Details** side-by-side with the **Claimant's Answers** and approves (`APPROVED` → Lost & Found items become `RETURNED`) or rejects (`REJECTED`). Notifications are sent to the claimant (`11`).

---

## 4. File Handling & Storage

| Path / Class | Purpose |
|---|---|
| `data/store/users.dat`, `lost_items.dat`, `found_items.dat`, `matches.dat`, `claims.dat`, `notifications.dat` | Escaped pipe-delimited UTF-8 files managed by `BaseDAO` and `*DAO` classes (auto-seeded on first run; persists across restarts) |
| `data/logs/campus_activity.log` | Thread-safe timestamped activity log (`ActivityLogger`, redacts password/secret patterns) |
| `data/exports/` | Exported `.txt` recovery reports (`ReportFileExporter`) and `.csv` item files (`CsvHandler`) |
| `ByteStreamBackupUtil` | Byte-level copy using `FileInputStream` & `FileOutputStream` |
| `TokenConfigParser` | Key-value parser using `StreamTokenizer` |

---

## 5. Matching Algorithm (Simple 100-Point Breakdown)

| Attribute | Max Points | Logic |
|---|---:|---|
| **Category** | 30 | Exact match (`equalsIgnoreCase`) = 30; partial substring = 15; else 0 |
| **Item Name** | 25 | Exact normalized match = 25; substring = 20; Jaccard word overlap × 25 (+ description boost up to 25) |
| **Location** | 25 | Exact normalized match = 25; substring = 18; Jaccard word overlap × 20 |
| **Date Proximity** | 20 | 0 days = 20; 1–2 days = 16; 3–5 days = 12; 6–10 days = 6; >10 days = 0 |

Bands (`MatchLevel`): **80–100 = `HIGH`**, **50–79 = `POSSIBLE`**, **< 50 = `LOW`**.

---

## 6. Important Classes

- `Main` — Entry point (`Scanner(System.in)` → `ConsoleApp.run()`).
- `console.ConsoleApp` — Menu-driven terminal UI & role-based routing.
- `models.*` — `User`, `Student`, `Admin`, `CampusItem`, `LostItem`, `FoundItem`, `PublicFoundItemView`, `MatchResult`, `Claim`, `Notification`.
- `dao.*` — `BaseDAO`, `UserDAO`, `LostItemDAO`, `FoundItemDAO`, `MatchDAO`, `ClaimDAO`, `NotificationDAO`.
- `services.*` — `AuthService`, `ItemService`, `MatchingService`, `ClaimService`, `ItemStreamService`, `ReportService`.
- `threads.*` — `ThreadCoordinator`, `BackgroundMatcherThread`, `DashboardStatsTask`, `NotificationBroker`, `NotificationProducerTask`, `NotificationConsumerThread`.

---

## 7. How to Compile and Run

```powershell
.\build.ps1
.\run.ps1
```
Demo Logins:
- **Student:** `25CSE001` / `Student@123` (or `25CSE002` / `Student@123`)
- **Admin:** `ADM001` / `Admin@123`

Run automated verification suites:
```powershell
.\run.ps1 -MainClass "demos.Phase1VerificationTest"
.\run.ps1 -MainClass "demos.Phase6ADemosVerificationTest"
.\run.ps1 -MainClass "demos.ConsoleAppVerificationTest"
```

---

## 8. 30 Likely Viva Questions & Short Answers

1. **Why is this a console application without a database?**  
   To demonstrate Core Java concepts (OOP, Collections, File Handling, Exceptions, Multithreading, Streams, Generics) directly in the terminal with zero external database dependencies.
2. **Where is abstraction used?**  
   `User` and `CampusItem` (and `BaseDAO`) are `abstract` classes defining shared fields and abstract methods like `getDashboardTitle()` and `canVerifyClaims()` implemented by subclasses.
3. **How is inheritance demonstrated?**  
   `Student` and `Admin` extend `User`; `LostItem` and `FoundItem` extend `CampusItem`; all DAOs extend `BaseDAO`.
4. **Give an example of runtime polymorphism in your project.**  
   `User[] users = {student, admin};` or `UserDAO.findByUniversityId()` returning a `User` reference that dynamically dispatches `Student` or `Admin` `canVerifyClaims()` and `getDashboardTitle()`.
5. **Difference between method overloading and overriding in your code?**  
   Overriding: `Student.canVerifyClaims()` overrides `User.canVerifyClaims()`. Overloading: `MatchingService.calculateScore(lost, found)` and `calculateScore(lost, found, includeDescriptionBoost)`.
6. **Which interfaces did you create and why?**  
   `Searchable` (`matchesKeyword`), `Reportable` (`generateSummary`), `Verifiable` (`isVerified`, `markVerified`), and `Repository<T>`.
7. **How is encapsulation enforced?**  
   All model fields are `private` with controlled `public` getters and setters, and inputs are validated through `ValidationUtil`.
8. **What is the role of `this` and `static`?**  
   `this` chains constructors (`this(...)`) and disambiguates fields; `static` tracks `User.activeSessionUserCount`, `CampusItem.totalCreatedInstances`, and constants like `MatchingService.WEIGHT_CATEGORY`.
9. **How are passwords stored securely?**  
   `PasswordUtil` hashes passwords using `PBKDF2WithHmacSHA256` with a unique 16-byte `SecureRandom` salt per user and 65,536 iterations, verified via constant-time `MessageDigest.isEqual()`.
10. **What custom exceptions did you create and are they checked or unchecked?**  
    `InvalidItemException`, `UserNotFoundException`, `DuplicateReportException`, `InvalidClaimException`, and `StorageException` — all extend `Exception`, making them checked exceptions.
11. **Difference between `throw` and `throws`?**  
    `throw` explicitly throws an exception instance (`throw new InvalidItemException(...)`); `throws` declares in the method signature that the caller must handle it.
12. **Where did you use `try-with-resources`?**  
    In `BaseDAO`, `CsvHandler`, `ReportFileExporter`, `ActivityLogger`, `ByteStreamBackupUtil`, and `TokenConfigParser` to close streams automatically.
13. **Why did you use `ArrayList` vs `LinkedList`?**  
    `ArrayList` provides fast indexed access for item lists in DAOs and cache; `LinkedList` implements `Queue<Claim>` and `notificationHistory` for FIFO queue operations.
14. **Why use `HashSet`, `LinkedHashSet`, and `TreeSet`?**  
    `HashSet` for O(1) duplicate report key checks, `LinkedHashSet` to preserve category insertion order, and `TreeSet` for alphabetically sorted unique locations.
15. **How do `HashMap`, `LinkedHashMap`, and `TreeMap` differ in `CampusDataCache`?**  
    `HashMap` gives O(1) lookup by `itemId`, `LinkedHashMap` preserves metric insertion order for dashboard summaries, and `TreeMap` keeps category counts sorted.
16. **How is `PriorityQueue` used?**  
    In `CampusDataCache.matchPriorityQueue` using `MatchResult.compareTo()` so the highest-scoring matches are retrieved first.
17. **What is the difference between `Comparable` and `Comparator`?**  
    `Comparable` defines natural ordering inside the class (`CampusItem.compareTo` by date, `MatchResult.compareTo` by score); `Comparator` defines external custom sort orders (`BY_CATEGORY_THEN_DATE`, `BY_NAME`).
18. **Why use `Iterator.remove()` instead of a `for-each` loop when deleting?**  
    Removing directly during a `for-each` loop throws `ConcurrentModificationException`; `Iterator.remove()` safely updates the collection (`CampusDataCache.pruneMatchesBelowThreshold`).
19. **How does `StringBuilder` differ from `StringBuffer`?**  
    `StringBuilder` is faster and non-synchronized (used in `ReportService.generateFormattedRecoveryReport`); `StringBuffer` is synchronized/thread-safe (used in `ActivityLogger` and `ReportService.sessionAuditBuffer`).
20. **How does the 100-point matching algorithm work?**  
    Category (30) + Item Name (25) + Location (25) + Date Proximity (20), categorized as `HIGH` (80–100), `POSSIBLE` (50–79), or `LOW` (<50).
21. **Does a 100% match automatically prove ownership?**  
    No. Match score is strictly advisory. A student must submit ownership answers, and an `Admin` must verify and approve the claim before status becomes `RETURNED`.
22. **How do you prevent students from cheating using Found Item details?**  
    Students only receive `PublicFoundItemView` (name, category, approximate area, date, status). Descriptions, contents, exact spots, storage locations, and finder IDs are stripped at the service layer (`ItemService.getPublicFoundItems()`).
23. **Where are role-based permissions enforced?**  
    In the service layer (`ClaimService.verifyClaim`, `ClaimService.getAdminClaimReviewData`, `ClaimService.getClaimsForUser`, `ItemService.getAllFoundItemsAuthorized`, `ItemService.deleteFoundItemAuthorized`) as well as the console menu.
24. **How is data persisted without a database?**  
    Each DAO maintains an in-memory `ArrayList` and writes/reads escaped UTF-8 text records under `data/store/*.dat` on every insert, update, or delete.
25. **How do you handle duplicate reports and self-claims?**  
    `LostItemDAO` and `FoundItemDAO` throw `DuplicateReportException` for active duplicates; `ClaimDAO` blocks duplicate `PENDING` claims; `ClaimService` blocks claiming an item you reported as found.
26. **How is multithreading used meaningfully?**  
    `BackgroundMatcherThread` (`extends Thread`) runs smart matching without duplicate concurrent runs; `NotificationBroker` + `NotificationConsumerThread` implement Producer-Consumer with `wait()` and `notifyAll()`.
27. **What is the difference between `start()` and `run()` on a `Thread`?**  
    `start()` allocates a new thread and invokes `run()` asynchronously; calling `run()` directly runs synchronously on the calling thread (`ThreadLifecycleAndRaceDemo`).
28. **How do `wait()` and `notifyAll()` work in `NotificationBroker`?**  
    Consumers call `wait()` inside a `synchronized` loop when the queue is empty; producers add a `Notification` and call `notifyAll()` to wake waiting threads.
29. **Where are Java Streams and Generics used?**  
    `ItemStreamService` uses `filter()`, `map()`, `sorted()`, `distinct()`, `skip()`, `limit()`, and `groupingBy()`; `ServiceResponse<T>`, `Repository<T extends CampusItem>`, and `GenericCollectionUtils` demonstrate bounded generics and wildcards.
30. **What is `StreamTokenizer` used for?**  
    `TokenConfigParser` uses `StreamTokenizer` with `FileReader` to parse structured configuration files with comments, numbers, identifiers, and quoted strings.
