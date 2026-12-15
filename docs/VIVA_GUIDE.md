# Viva Preparation Guide — Smart Campus Lost & Found Management System (Console Edition)

**Course:** 25CSE0202 – Programming in Java  
**Architecture:** Pure Core Java Terminal/Console Application (Java Collections + Local UTF-8 File Persistence; zero external JARs or database servers)

---

## 1. Project Introduction

The **Smart Campus Lost & Found Management System** is a menu-driven Core Java console application built to manage lost and found campus belongings end-to-end. It replaces informal campus WhatsApp messages and paper security logs with a structured system that separates **Student** and **Admin** roles, protects confidential Found item details, scores potential matches automatically, and enforces **compulsory Admin verification** before any item is handed over (`RETURNED`).

---

## 2. Problem Statement

On university campuses, students frequently lose high-value and essential personal belongings (wallets, student ID cards, chargers, earbuds, keys, textbooks). Existing informal recovery practices suffer from three major flaws:
1. **Poor discoverability:** Finders and owners cannot easily filter reports by category, keyword, or location.
2. **Ownership-claim cheating risk:** If a public listing shows the full description and contents of a found item, a dishonest user can copy those details into a claim.
3. **No verification audit trail:** Handovers lack structured proof collection, Admin review notes, and status tracking.

---

## 3. Project Objectives

1. Authenticate Students and Admins safely using salted `PBKDF2WithHmacSHA256` password hashing (`AuthService`, `PasswordUtil`).
2. Persist Users, Lost Items, Found Items, Matches, Claims, and Notifications across restarts using Core Java file I/O (`BaseDAO`, `data/store/*.dat`).
3. Enforce a **Limited Public Information Policy** (`PublicFoundItemView`) so Students only see item name, category, approximate area, date found, and status.
4. Compute advisory 100-point matches (`MatchingService`, `BackgroundMatcherThread`) without auto-confirming ownership.
5. Require **compulsory Admin verification** (`ClaimService.verifyClaim`) comparing confidential Found item details side-by-side with the claimant's structured answers (`AdminClaimReviewData`).
6. Provide read/unread notifications, 2D category-status analytics (`ReportService`), `.txt` report export, CSV import/export, and byte-stream backups.

---

## 4. End-to-End Application Workflow

1. **Startup (`Main` → `ConsoleApp`):** Opens `Scanner(System.in)` via `try-with-resources`, loads `.dat` files into DAOs (seeding demo accounts/items if missing), syncs `CampusDataCache`, and starts `NotificationConsumerThread`.
2. **Register / Login (Options `1`, `2`):** Students register (validated email, phone, password; duplicate University ID/email rejected with `DuplicateReportException`) or log in using `25CSE001 / Student@123`. Admins log in with `ADM001 / Admin@123`.
3. **Report Lost / Found (Options `3`, `4`):** `ValidationUtil` validates inputs and dates; `LostItemDAO` / `FoundItemDAO` block duplicate active reports and persist to `data/store/lost_items.dat` and `found_items.dat`.
4. **Browse / Search Found & Lost Items (Options `5`, `6`):**
   - Found items return `PublicFoundItemView` (confidential description, storage desk, exact room, and finder ID are stripped).
   - Lost items use `ItemStreamService` (`filterByCategory`, `filterWithRule`, `sortByDateNewestFirst`).
5. **Run Smart Matching (Option `8`):** `ThreadCoordinator` triggers `BackgroundMatcherThread` → `MatchingService.runFullMatching()`. Scores pairs (`Category 30 + Name 25 + Location 25 + Date 20 = 100`), persists matches $\ge 30\%$, and updates `OPEN`/`AVAILABLE` items to `MATCHED` for scores $\ge 50\%$.
6. **Submit Ownership Claim (Option `9`):** Student chooses an unreturned Found item, optionally links their own Lost item, and answers 6 verification questions (`ClaimOwnershipDetails`). `ClaimService` blocks self-claims, foreign `LostItem` links, `RETURNED` items, and duplicate `PENDING` claims.
7. **Admin Verification (Option `10` → `1`):** Admin inspects `AdminClaimReviewData` (confidential `FoundItem` + claimant answers) side-by-side and chooses **Approve (`A`)** or **Reject (`R`)**:
   - **Approve:** Claim → `APPROVED`, FoundItem & linked LostItem → `RETURNED`, competing `PENDING` claims on the same FoundItem → auto-rejected, and notifications are saved for claimants.
   - **Reject:** Claim → `REJECTED`, FoundItem remains available, and claimant is notified.
8. **Notifications, Reports, CSV & Backup (Options `11`, `10→4`, `10→5`, `10→6`):** View/mark notifications read, export `.txt` recovery reports, export/import CSVs, view async dashboard metrics (`DashboardStatsTask`), and create byte-stream `.bak` backups (`ByteStreamBackupUtil`).

---

## 5. Explanation of Every Major Class

| Class | Package | Role & Responsibilities |
|---|---|---|
| `Main` | *(default)* | Entry point; creates `Scanner(System.in)` in `try-with-resources` and runs `ConsoleApp`. |
| `ConsoleApp` | `console` | Menu-driven terminal UI (`0–12` main menu, `0–6` Admin menu), input prompts, EOF exit safety, and service wiring. |
| `User`, `Student`, `Admin` | `models` | Abstract `User` base class + concrete `Student` (`department`) and `Admin` (`officeLocation`) subclasses enforcing RBAC (`canVerifyClaims()`). |
| `CampusItem`, `LostItem`, `FoundItem` | `models` | Abstract `CampusItem` base class implementing `Searchable`, `Reportable`, `Comparable<CampusItem>`, extended by `LostItem` (`distinctiveMarks`) and `FoundItem` (`storageLocation`, `handedToSecurity`). |
| `PublicFoundItemView` | `models` | Restricted projection exposing only public Found item fields to Students. |
| `Claim`, `ClaimOwnershipDetails`, `AdminClaimReviewData` | `models` | Ownership claim entity implementing `Verifiable` & `Reportable`, 6-question proof formatter, and Admin side-by-side review bundle. |
| `MatchResult`, `Notification` | `models` | Smart match candidate (`Comparable<MatchResult>` descending by score) and user alert entity. |
| `BaseDAO` & `*DAO` (`UserDAO`, `LostItemDAO`, `FoundItemDAO`, `MatchDAO`, `ClaimDAO`, `NotificationDAO`) | `dao` | Synchronized in-memory `ArrayList` + escaped pipe-delimited UTF-8 file persistence in `data/store/*.dat`. |
| `AuthService` | `services` | Student/Admin registration, login by University ID or email, PBKDF2 password verification, logout, and `requireAdmin()`. |
| `ItemService` | `services` | Lost/Found CRUD coordination, `PublicFoundItemView` projection, Admin-authorized full Found view/delete, and `CampusDataCache` sync. |
| `MatchingService` | `services` | 100-point matching engine (`calculateScore`, `explainScore`, `explainPublicMatch`, `runFullMatching`). |
| `ClaimService` | `services` | Structured claim submission, ownership checks, Admin verification, competing-claim auto-closure, and notifications. |
| `ItemStreamService` | `services` | Functional Interface `ItemFilterRule<T>` and Stream API filtering, sorting, pagination, and grouping. |
| `ReportService` | `services` | 2D `int[][]` category-status matrix and `StringBuilder` formatted recovery report + `StringBuffer` audit log. |
| `CampusDataCache` | `collections` | Centralized collections cache (`ArrayList`, `HashMap`, `HashSet`, `LinkedHashSet`, `TreeSet`, `TreeMap`, `LinkedHashMap`, `Queue`, `Deque`, `PriorityQueue`). |
| `Repository<T>`, `InMemoryItemRepository<T>`, `ServiceResponse<T>`, `GenericCollectionUtils` | `generics` | Bounded generic contract, in-memory map repo, uniform service wrapper, and `? extends` / `? super` wildcard helpers. |
| `ThreadCoordinator`, `BackgroundMatcherThread`, `DashboardStatsTask`, `NotificationBroker`, `NotificationProducerTask`, `NotificationConsumerThread` | `threads` | Safe thread lifecycle management, duplicate-match guard, async dashboard loader, and `wait()`/`notifyAll()` Producer-Consumer broker. |
| `CsvHandler`, `ReportFileExporter`, `ByteStreamBackupUtil`, `TokenConfigParser`, `ActivityLogger` | `filehandling` | Character-stream CSV/report I/O, byte-stream `.dat` backup, `StreamTokenizer` config parser, and password-redacted logger. |
| `PasswordUtil`, `ValidationUtil` | `utilities` | Salted `PBKDF2WithHmacSHA256` hashing and strict item/email/phone/date/password/claim validation. |

---

## 6. Explanation of Important Methods

- `PasswordUtil.hashPassword(String)` & `verifyPassword(String, String)` (`src/utilities/PasswordUtil.java`): Generates a 16-byte `SecureRandom` salt, runs 65,536 PBKDF2-HMAC-SHA256 iterations, clears the `char[]` in `finally`, and compares hashes in constant time with `MessageDigest.isEqual()`.
- `BaseDAO.joinCells(String...)` & `splitCells(String)` (`src/dao/BaseDAO.java`): Escapes `\`, `|`, `\n`, `\r` so multi-line claim proofs or item descriptions never break pipe-delimited `.dat` storage.
- `MatchingService.calculateScore(LostItem, FoundItem, boolean)` (`src/services/MatchingService.java`): Computes Category (30) + Name/Description Jaccard overlap (25) + Location similarity (25) + Date proximity (20), rounded to 1 decimal place.
- `ClaimService.submitClaim(...)` (`src/services/ClaimService.java`): Blocks Admins from claiming, validates proof length, blocks `RETURNED` items, blocks self-claims, verifies `lostId` belongs to the claimant, and saves `PENDING` claim + finder notification.
- `ClaimService.verifyClaim(...)` (`src/services/ClaimService.java`): Verifies Admin role, ensures claim is `PENDING` and FoundItem is not already `RETURNED`, marks Claim `APPROVED`/`REJECTED`, sets Lost & Found items `RETURNED`, auto-closes competing `PENDING` claims on the same FoundItem, and creates notifications.
- `NotificationBroker.publish(Notification)` & `take()` (`src/threads/NotificationBroker.java`): Synchronized bounded buffer using `while (...) wait();` and `notifyAll()` for thread-safe Producer-Consumer coordination.

---

## 7. OOP Concepts with Actual Code Examples

1. **Abstraction:** `User` (`src/models/User.java`) declares `public abstract String getDashboardTitle();` and `public abstract boolean canVerifyClaims();`. `CampusItem` (`src/models/CampusItem.java`) and `BaseDAO` (`src/dao/BaseDAO.java`) are also `abstract`.
2. **Inheritance:** `Student extends User`, `Admin extends User`, `LostItem extends CampusItem`, `FoundItem extends CampusItem`, and all 6 DAOs extend `BaseDAO`.
3. **Encapsulation:** Private fields (`private String passwordHash;`, `private ItemStatus status;`) with getters/setters and `ValidationUtil.validateItem(...)` before DAO insertion.
4. **Polymorphism (Overriding + Runtime Dispatch):**
   - `User[] users = {student, admin};` in `Phase1VerificationTest` calls `u.getDashboardTitle()` and `u.canVerifyClaims()`, dispatching `Student` (`false`) vs `Admin` (`true`) at runtime.
   - `CampusItem[] items = {lost, found};` dispatches `generateSummary()` and `getReportType()`.
5. **Method Overloading:**
   - `CampusItem.matchesKeyword(String keyword)` and `matchesKeyword(String keyword, boolean searchDescription)` (`src/models/CampusItem.java`).
   - `MatchingService.calculateScore(LostItem, FoundItem)` and `calculateScore(LostItem, FoundItem, boolean)` (`src/services/MatchingService.java`).
6. **Interfaces:** `Searchable` (`matchesKeyword`), `Reportable` (`getReportType`, `generateSummary`), `Verifiable` (`isVerified`, `markVerified`), `Comparable<CampusItem>`, `Comparable<MatchResult>`, and `Repository<T extends CampusItem>`.

---

## 8. Collections with Actual Implementation Examples

All centralized in `src/collections/CampusDataCache.java` and `src/dao/*`:
- **`ArrayList`:** `lostItems`, `foundItems` in `CampusDataCache` and all DAO lists for fast iteration and `Collections.sort()`.
- **`HashMap`:** `lostById`, `foundById` (`Map<Integer, LostItem>`) for $O(1)$ ID lookup; `ConsoleApp.handleFindMatches()` maps item IDs for display.
- **`HashSet`:** `activeReportKeys` in `CampusDataCache` for deduplicating keys; `MatchingService.jaccardTokenOverlap()` computes word set union/intersection.
- **`LinkedHashSet`:** `CampusDataCache.categories` preserves default category insertion order while preventing duplicates.
- **`TreeSet`:** `CampusDataCache.sortedLocations` (`new TreeSet<>(String.CASE_INSENSITIVE_ORDER)`) keeps unique campus locations sorted alphabetically.
- **`TreeMap`:** `CampusDataCache.getCategoryCounts()` stores sorted category frequencies using `Collections.frequency()`.
- **`LinkedHashMap`:** `CampusDataCache.getDashboardSummary()` preserves deterministic insertion order of dashboard metrics.
- **`Queue` (`LinkedList`):** `pendingClaimsQueue` models FIFO Admin verification order (`offer()`, `peek()`).
- **`Deque` (`ArrayDeque`):** `recentActivities` maintains a bounded 50-entry recent event feed (`addFirst()`, `removeLast()`).
- **`PriorityQueue`:** `matchPriorityQueue` uses `MatchResult.compareTo()` so highest-scoring matches are polled first (`getTopMatches(limit)`).
- **`Iterator.remove()` & `ListIterator`:** `CampusDataCache.pruneMatchesBelowThreshold()` uses `Iterator.remove()` safely; `demos.ListIteratorDemo` demonstrates bidirectional `hasNext()`/`hasPrevious()`, `set()`, and `add()`.

---

## 9. JDBC vs. File Handling Explanation

- **Why File Handling is used in the active project:** Originally, an earlier prototype used Swing + MySQL (`backup_swing_mysql/` and `sql/`). It was converted into a **pure Core Java Console + File Persistence** application (`BaseDAO` + `data/store/*.dat`) so it compiles and runs with **zero external JARs or MySQL installation** during university lab evaluation/viva.
- **How File Handling works:**
  - `BaseDAO` reads/writes UTF-8 `.dat` files (`BufferedReader`/`BufferedWriter` with `FileReader`/`FileWriter` in `try-with-resources`) and escapes `|`, `\`, `\n`, `\r`.
  - `CsvHandler` exports/imports CSVs using character streams and RFC-style quote escaping (`""`).
  - `ReportFileExporter` writes and reads `.txt` analytics reports.
  - `ByteStreamBackupUtil` copies `.dat` files byte-for-byte using `FileInputStream` and `FileOutputStream` with a 4096-byte buffer.
  - `TokenConfigParser` parses key-value rule files using `StreamTokenizer`.
  - `ActivityLogger` appends timestamped, password-redacted events to `data/logs/campus_activity.log` using `FileWriter(..., true)` and `StringBuffer`.

---

## 10. Exception Handling Explanation

- **5 Custom Checked Exceptions (`src/exceptions/`):** `InvalidItemException`, `UserNotFoundException`, `DuplicateReportException`, `InvalidClaimException`, `StorageException` (all extend `Exception`, forcing callers to handle or propagate with `throws`).
- **Unchecked Exceptions:** `IllegalArgumentException` for programming/format guards (`ValidationUtil.validateEmail`, `validatePhone`, `validatePlainPassword`, `PasswordUtil.hashPassword`).
- **`try-catch-finally` & Multi-Catch:** `PasswordUtil.pbkdf2()` catches `NoSuchAlgorithmException | InvalidKeySpecException` and clears `char[]` in `finally`; `Phase1VerificationTest` demonstrates `InvalidClaimException | IllegalArgumentException` with `finally`.
- **`try-with-resources`:** Used across `BaseDAO`, `CsvHandler`, `ReportFileExporter`, `ByteStreamBackupUtil`, `TokenConfigParser`, `ActivityLogger`, and `Main` (`Scanner`).
- **Corruption Tolerance:** All `*DAO.load()` methods wrap each line parse in a `try-catch` so one corrupted line logs a warning to `System.err` and skips that line instead of aborting valid records.

---

## 11. Concurrency Explanation

- **`BackgroundMatcherThread extends Thread` (`src/threads/BackgroundMatcherThread.java`):** Runs `MatchingService.runFullMatching()` off the caller thread; uses `private static final Object MATCH_LOCK` and `private static volatile boolean matchingRunning` to prevent duplicate concurrent matching runs, plus `requestCancel()` + `interrupt()`.
- **`DashboardStatsTask implements Runnable` (`src/threads/DashboardStatsTask.java`):** Loads items, matches, and claims into `CampusDataCache` asynchronously for Admin Option 6 (`Dashboard`).
- **Producer-Consumer (`NotificationBroker`, `NotificationProducerTask`, `NotificationConsumerThread`):** Bounded `Queue<Notification>` (capacity 64) using `synchronized` methods, `while (...) wait()`, and `notifyAll()` for graceful shutdown (`requestShutdown()`).
- **`ThreadCoordinator` (`src/threads/ThreadCoordinator.java`):** Coordinates daemon consumer startup, background matching, `join(timeout)`, and clean shutdown.

---

## 12. Lambda Expressions & Stream API Explanation

Implemented in `src/services/ItemStreamService.java` and `ReportService.java`:
- **Custom `@FunctionalInterface`:** `ItemStreamService.ItemFilterRule<T extends CampusItem>` (`boolean test(T item)`), invoked via lambda `item -> item.matchesKeyword(keyword)` in `ConsoleApp` and `rule::test` method reference.
- **Stream Operations:** `filter()`, `map()`, `sorted()`, `distinct()`, `skip()`, `limit()`, `count()`, `collect(Collectors.toList())`, and `Collectors.groupingBy(CampusItem::getCategory, Collectors.counting())`.
- **Method References:** `CampusItem::getCategory`, `CampusItem::getEventDate`, `Objects::nonNull`, `String::trim`, `String::compareToIgnoreCase`.
- **Lazy Evaluation Demo:** `demos.StreamLazyEvaluationDemo` proves intermediate `filter`/`map` do not execute until terminal `findFirst()` triggers short-circuiting.

---

## 13. Important Design Decisions

1. **Limited Public Information Policy (`PublicFoundItemView`):** Prevents false claims by stripping confidential descriptions, storage locations, exact rooms, and finder IDs at the service layer (`ItemService.getPublicFoundItems()`).
2. **Advisory Matching + Compulsory Admin Verification:** `MatchingService` never sets status to `RETURNED`; only `ClaimService.verifyClaim()` by an `Admin` can approve a claim and mark items `RETURNED`.
3. **Salted PBKDF2 Password Hashing:** Avoids plaintext or unsalted MD5/SHA-1; uses 65,536 iterations + 16-byte random salt + constant-time comparison.
4. **Pure Core Java File Persistence:** Eliminates external database setup failures during viva while preserving clean DAO separation (`BaseDAO` abstraction).

---

## 14. Common Bugs & Their Solutions (Real Issues Audited & Fixed)

1. **EOF Infinite Loop in `ConsoleApp`:** When `Scanner` reached EOF (`!hasNextLine()`), `readLine()` returned `""`, causing `run()` and `handleAdminMenu()` to loop forever printing "Invalid option". **Fix:** Check `if (!scanner.hasNextLine()) break;` before reading menu choice.
2. **Silent File Load Failure in DAOs:** `*DAO.load()` wrapped the entire `for` loop in `catch (Exception ignored) {}`, so one corrupted line aborted loading all remaining records silently. **Fix:** Move `try-catch` inside the per-line loop and print diagnostic warnings to `System.err`.
3. **Competing Claims & Double-Approval Bug (`ClaimService`):** Approving one claim didn't block approving a second pending claim on the same `FoundItem` or close competing claims. **Fix:** Reject approval if `FoundItem` is already `RETURNED`, and auto-close other `PENDING` claims on the same `foundId` with claimant notifications.
4. **Foreign `LostItem` Linking Bug (`ClaimService`):** A student could link another student's `lostId` to their claim, and approval would mark the other student's `LostItem` as `RETURNED`. **Fix:** Enforce `lostItem.getUserId() == currentUser.getUserId()` in `ClaimService.submitClaim()` and `ConsoleApp.handleSubmitClaim()`.
5. **Out-of-Range Numeric Category Input (`ConsoleApp.promptCategory()`):** Entering `"9"` fell through `if (idx >= 1 && idx <= 8)` and stored `"9"` as a category name. **Fix:** Throw `InvalidItemException` when numeric input is outside `1..8`.
6. **NullPointerException on Null Lists in Streams/Reports:** Passing `null` lists to `ItemStreamService` or `ReportService` crashed `.stream()` / `.size()`. **Fix:** Added defensive null guards returning empty collections/safe defaults.

---

## 15. 45 Likely Viva Questions & Answers

1. **Why is this a console application without MySQL?**  
   To focus on Core Java (OOP, Collections, File Handling, Exceptions, Multithreading, Streams, Generics) so it runs on any JDK with zero external JARs or DB servers.
2. **Where is the earlier MySQL/Swing version?**  
   Archived in `backup_swing_mysql/` and `sql/` for reference; the active codebase in `src/` uses pure Core Java console + file persistence.
3. **Where is abstraction used in your project?**  
   `User`, `CampusItem`, and `BaseDAO` are `abstract` classes defining shared state and abstract contracts like `User.getDashboardTitle()` and `User.canVerifyClaims()`.
4. **How is inheritance implemented?**  
   `Student` and `Admin` extend `User`; `LostItem` and `FoundItem` extend `CampusItem`; all 6 DAOs extend `BaseDAO`.
5. **Give an example of runtime polymorphism in your code.**  
   `User[] users = {student, admin};` in `Phase1VerificationTest` or `AuthService.login()` returning `User` (actually `Student` or `Admin`) and dynamically dispatching `canVerifyClaims()` and `getDashboardTitle()`.
6. **Difference between method overloading and method overriding in your project?**  
   Overriding: `Admin.canVerifyClaims()` overrides `User.canVerifyClaims()`. Overloading: `MatchingService.calculateScore(LostItem, FoundItem)` vs `calculateScore(LostItem, FoundItem, boolean)`.
7. **Which interfaces did you create and why?**  
   `Searchable` (`matchesKeyword`), `Reportable` (`getReportType`, `generateSummary`), `Verifiable` (`isVerified`, `markVerified`), `Repository<T>`, and `@FunctionalInterface ItemFilterRule<T>`.
8. **How is encapsulation enforced?**  
   All model fields are `private` with `public` getters/setters, and business constraints are validated via `ValidationUtil` and service methods before persistence.
9. **How are `this` and `static` used?**  
   `this(...)` chains constructors in `User`, `CampusItem`, and `Claim`; `static` maintains `User.activeSessionUserCount`, `CampusItem.totalCreatedInstances`, and constants like `MatchingService.WEIGHT_CATEGORY`.
10. **Why did you use wrapper classes (`Integer`, `Double`, `Boolean`)?**  
    Nullable fields like `Claim.lostId`, `Claim.reviewedBy`, and `MatchResult.matchId` can be `null`, and collections (`Map<Integer, LostItem>`, `List<MatchResult>`) require object types.
11. **How are passwords stored securely?**  
    `PasswordUtil` uses `PBKDF2WithHmacSHA256` with a unique 16-byte `SecureRandom` salt and 65,536 iterations, verified in constant time with `MessageDigest.isEqual()`.
12. **Why clear the `char[]` password in `PasswordUtil.pbkdf2()`'s `finally` block?**  
    `spec.clearPassword()` wipes sensitive password characters from memory immediately after hashing, even if an exception occurs.
13. **What custom exceptions did you create? Are they checked or unchecked?**  
    `InvalidItemException`, `UserNotFoundException`, `DuplicateReportException`, `InvalidClaimException`, and `StorageException` — all extend `Exception` (checked exceptions).
14. **Difference between checked and unchecked exceptions in your project?**  
    Checked exceptions (`InvalidItemException`, `StorageException`) must be declared with `throws` and caught; unchecked `IllegalArgumentException` handles invalid format arguments (`validateEmail`, `validatePhone`).
15. **Difference between `throw` and `throws`?**  
    `throw` throws an exception object at runtime (`throw new InvalidClaimException(...)`); `throws` declares in a method signature that callers must handle or propagate the exception.
16. **Where do you use `try-with-resources`?**  
    In `BaseDAO`, `CsvHandler`, `ReportFileExporter`, `ByteStreamBackupUtil`, `TokenConfigParser`, `ActivityLogger`, and `Main` (`Scanner`) so streams close automatically.
17. **What happens if a `.dat` file has one corrupted line?**  
    Each DAO catches parsing errors per line, prints a warning to `System.err`, and skips the bad line so valid records still load.
18. **Why use `ArrayList` vs `LinkedList`?**  
    `ArrayList` provides fast random access and sorting in DAOs and cache; `LinkedList` implements `Queue<Claim>` (`pendingClaimsQueue`) and `notificationHistory` for FIFO queue operations.
19. **Why use `HashSet`, `LinkedHashSet`, and `TreeSet`?**  
    `HashSet` for $O(1)$ duplicate keys and Jaccard word overlap; `LinkedHashSet` to preserve category order; `TreeSet` for alphabetically sorted unique campus locations.
20. **How do `HashMap`, `LinkedHashMap`, and `TreeMap` differ in `CampusDataCache`?**  
    `HashMap` gives $O(1)$ lookup by ID, `LinkedHashMap` preserves insertion order of dashboard summary metrics, and `TreeMap` sorts category frequency counts alphabetically.
21. **How does `PriorityQueue` work in `CampusDataCache`?**  
    `matchPriorityQueue` orders `MatchResult` objects using `MatchResult.compareTo()` (descending by score), so `peek()`/`poll()` always returns the highest-scoring match first.
22. **Difference between `Comparable` and `Comparator`?**  
    `Comparable` defines natural order inside the class (`CampusItem.compareTo` by newest date); `Comparator` defines external sort orders (`CampusDataCache.BY_CATEGORY_THEN_DATE`, `BY_NAME`).
23. **Why use `Iterator.remove()` instead of `List.remove()` inside a `for-each` loop?**  
    Modifying a list directly during `for-each` throws `ConcurrentModificationException`; `Iterator.remove()` safely deletes elements (`CampusDataCache.pruneMatchesBelowThreshold`).
24. **What does `ListIterator` allow that `Iterator` does not?**  
    Bidirectional traversal (`hasPrevious()`, `previous()`), in-place replacement (`set()`), and insertion (`add()`), shown in `demos.ListIteratorDemo`.
25. **Difference between `StringBuilder` and `StringBuffer`?**  
    `StringBuilder` is faster and unsynchronized (`ReportService.generateFormattedRecoveryReport`, `MatchingService.explainScore`); `StringBuffer` is synchronized/thread-safe (`ActivityLogger.memoryLog`, `ReportService.sessionAuditBuffer`).
26. **How does the String Constant Pool work (`==` vs `.equals()`)?**  
    String literals share pooled references (`==` is true), whereas `new String(...)` creates a heap object (`==` is false, `.equals()` is true). `intern()` returns the pooled reference (`demos.StringPoolAndImmutabilityDemo`).
27. **How does the 100-point smart matching algorithm calculate scores?**  
    Category (`30`) + Item Name/Description Jaccard overlap (`25`) + Location similarity (`25`) + Date proximity (`20`), mapped to `HIGH` ($\ge 80$), `POSSIBLE` ($50\text{--}79$), or `LOW` ($<50$).
28. **Can a 100% match automatically return an item to a student?**  
    No. Matching is strictly advisory (`MATCHED` status at best). Only an `Admin` calling `ClaimService.verifyClaim(..., true, ...)` can set `RETURNED`.
29. **How do you prevent students from seeing confidential Found item details?**  
    `ItemService.getPublicFoundItems()` maps `FoundItem` to `PublicFoundItemView`, hiding description, exact sub-location, storage location, security handover flag, and finder user ID.
30. **How do you prevent a student from cheating on claims?**  
    Students cannot view confidential Found details, cannot self-claim items they found, cannot link someone else's `LostItem`, and must answer 6 ownership questions reviewed side-by-side by an Admin.
31. **What happens to other pending claims if an Admin approves one claim on a Found item?**  
    `ClaimService.verifyClaim()` marks the `FoundItem` as `RETURNED`, auto-rejects all other `PENDING` claims for that `foundId`, and notifies those claimants.
32. **Where is role-based access control (RBAC) enforced?**  
    At both the console menu (`ConsoleApp.handleAdminMenu`) and the service layer (`ItemService.requireAdmin`, `ClaimService.verifyClaim`, `ClaimService.getAdminClaimReviewData`, `ClaimService.getClaimsForUser`).
33. **How does `BaseDAO` store text safely when descriptions contain `|` or newlines?**  
    `BaseDAO.joinCells()` escapes `\`, `|`, `\n`, `\r` (`\|`, `\n`, etc.), and `splitCells()` unescapes them cleanly on read.
34. **Difference between byte streams and character streams in your project?**  
    `ByteStreamBackupUtil` uses `FileInputStream`/`FileOutputStream` for raw byte-for-byte `.dat` backups; `BaseDAO`, `CsvHandler`, and `ReportFileExporter` use `FileReader`/`FileWriter` with UTF-8 encoding for text.
35. **What is `StreamTokenizer` used for?**  
    `TokenConfigParser` uses `StreamTokenizer` to parse key-value configuration files supporting `#` / `//` comments, numbers, identifiers, and quoted strings.
36. **How does `ActivityLogger` protect sensitive data?**  
    `ActivityLogger.sanitize()` uses regex to redact `password=...`, `secret=...`, and `token=...` values before appending to `data/logs/campus_activity.log`.
37. **How is multithreading used in the application?**  
    `BackgroundMatcherThread` runs matching off the main thread, `DashboardStatsTask` loads dashboard metrics asynchronously, and `NotificationBroker` + `NotificationConsumerThread` process queued notifications.
38. **Difference between `Thread.start()` and `Thread.run()`?**  
    `start()` creates a new OS/JVM thread and invokes `run()` asynchronously; calling `run()` directly executes synchronously on the caller's thread (`ThreadLifecycleAndRaceDemo`).
39. **How do you prevent duplicate concurrent matching runs?**  
    `ThreadCoordinator.triggerBackgroundMatching()` checks `activeMatcherThread.isAlive()` and `BackgroundMatcherThread.isMatchingRunning()`, and `BackgroundMatcherThread.run()` synchronizes on `MATCH_LOCK`.
40. **How do `wait()` and `notifyAll()` work in `NotificationBroker`?**  
    `take()` calls `wait()` in a `while (queue.isEmpty() && !shutdownRequested)` loop; `publish()` and `requestShutdown()` call `notifyAll()` to wake waiting threads.
41. **Why use `volatile` on `NotificationBroker.shutdownRequested` and `BackgroundMatcherThread.cancelled`?**  
    `volatile` guarantees immediate cross-thread visibility of flag updates without CPU cache staleness.
42. **What is a daemon thread and where is one used?**  
    A daemon thread (`setDaemon(true)`) does not block JVM exit; `NotificationConsumerThread` is started as a daemon worker by `ConsoleApp`.
43. **How are Lambda expressions and Method References used?**  
    `ItemStreamService` uses `@FunctionalInterface ItemFilterRule<T>` with `rule::test`, `CampusItem::getCategory`, and lambdas like `item -> item.matchesKeyword(keyword)`.
44. **What does "lazy evaluation" mean in Java Streams?**  
    Intermediate operations (`filter`, `map`) do not execute until a terminal operation (`collect`, `findFirst`) runs; `StreamLazyEvaluationDemo` proves `findFirst()` stops after the first match.
45. **How are Generics and bounded wildcards (`? extends`, `? super`) used?**  
    `ServiceResponse<T>`, `Repository<T extends CampusItem>`, `GenericCollectionUtils.extractSummaries(List<? extends CampusItem>)` (producer/read), and `copyLostItems(List<? super LostItem>, ...)` (consumer/write).
