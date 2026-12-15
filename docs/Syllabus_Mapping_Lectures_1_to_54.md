# Syllabus Mapping — Programming in Java (Lectures 1–54)

This mapping traces topics from **Lectures 1–54** to their actual implementation in the active Console + File Persistence codebase, clearly distinguishing **Core Application Code** from **Standalone Viva Demonstrations (`src/demos/`)**.

---

## Lectures 1–5: Object-Oriented Programming

| Syllabus Topic | Core Application Implementation (File & Method/Symbol) | Standalone Demo (if any) |
|---|---|---|
| Classes & Objects | `src/models/User.java`, `Student.java`, `Admin.java`, `LostItem.java`, `FoundItem.java`, `PublicFoundItemView.java`, `MatchResult.java`, `Claim.java`, `Notification.java` | `src/demos/Phase1VerificationTest.java` |
| Methods & Constructors | Overloaded constructors in `User`, `CampusItem`, `LostItem`, `FoundItem`, `MatchResult`, `Claim`, `Notification` | `Phase1VerificationTest.testOopAndPolymorphism()` |
| `this` keyword | Constructor chaining `this(...)` and field assignment in `User.java`, `CampusItem.java`, `Claim.java` | — |
| `static` variables & methods | `User.activeSessionUserCount`, `User.getActiveSessionUserCount()`, `CampusItem.totalCreatedInstances`, `MatchLevel.fromScore()`, `MatchingService.WEIGHT_*` | `Phase1VerificationTest.testOopAndPolymorphism()` |
| Inheritance | `Student` and `Admin` extend `User`; `LostItem` and `FoundItem` extend `CampusItem`; all 6 DAOs extend `BaseDAO` | — |
| Method Overriding | `Student`/`Admin.getDashboardTitle()`, `canVerifyClaims()`, `generateSummary()`; `LostItem`/`FoundItem.getReportType()`, `generateSummary()` | — |
| Method Overloading | `CampusItem.matchesKeyword(String)` & `matchesKeyword(String, boolean)`; `MatchingService.calculateScore(LostItem, FoundItem)` & `calculateScore(LostItem, FoundItem, boolean)` | — |
| Runtime Polymorphism | `User[]` and `CampusItem[]` dispatch; `UserDAO` returning `Student` or `Admin` as `User` | `Phase1VerificationTest.testOopAndPolymorphism()` |
| Abstract Classes & Interfaces | Abstract `User`, `CampusItem`, `BaseDAO`; interfaces `Searchable`, `Reportable`, `Verifiable`, `Repository<T>` | — |
| Encapsulation & Modelling | Private fields with getters/setters across `src/models/` and validation via `ValidationUtil` | — |

---

## Lectures 6–9: Arrays, Strings & Wrapper Classes

| Syllabus Topic | Core Application Implementation | Standalone Demo |
|---|---|---|
| Multidimensional Arrays | `ReportService.buildCategoryStatusMatrix()` (`int[][]` category × status) | — |
| String Immutability & String Pool | Used throughout `ValidationUtil` and `MatchingService` | `src/demos/StringPoolAndImmutabilityDemo.java` |
| String Comparison & Searching | `equalsIgnoreCase()`, `contains()`, `compareToIgnoreCase()` in `CampusItem.matchesKeyword()`, `PublicFoundItemView`, `MatchingService`, `ItemStreamService` | — |
| String Manipulation & Formatting | `trim()`, `toLowerCase()`, `replaceAll()`, `split()` in `MatchingService.normalize()`; `substring()` in `NotificationDAO.insert()`; `String.format()` in `ReportService`, `MatchResult`, `Claim`, `ActivityLogger` | — |
| `StringBuilder` & `StringBuffer` | `StringBuilder` in `ReportService.generateFormattedRecoveryReport()`, `MatchingService.explainScore()`, `BaseDAO.joinCells()`, `CsvHandler.parseCsvLine()`; `StringBuffer` in `ReportService.sessionAuditBuffer` & `ActivityLogger.memoryLog` | `StringPoolAndImmutabilityDemo.java` |
| Wrapper Classes (`Integer`, `Double`, `Boolean`) | `MatchResult` (`Integer matchId/lostId/foundId`, `Double matchScore`, `Boolean adminReviewed`); `Claim` (`Integer lostId/reviewedBy`); `FoundItem` (`Boolean handedToSecurity`); `Notification` (`Boolean read`); `CampusDataCache.getDashboardSummary()` | — |

---

## Lectures 10–15: Exception Handling & Integrated Coding

| Syllabus Topic | Core Application Implementation | Standalone Demo |
|---|---|---|
| Checked & Unchecked Exceptions | Checked: `InvalidItemException`, `UserNotFoundException`, `DuplicateReportException`, `InvalidClaimException`, `StorageException` (`src/exceptions/`); Unchecked: `IllegalArgumentException` in `ValidationUtil`, `PasswordUtil` | `src/demos/ExceptionPropagationDemo.java` |
| `try`, `catch`, `finally` | `PasswordUtil.pbkdf2()` (`finally` clears char array); verification suites' cleanup `finally` blocks | `Phase1VerificationTest.testExceptionsAndValidation()` |
| Multi-catch | `PasswordUtil.pbkdf2()` (`NoSuchAlgorithmException \| InvalidKeySpecException`); `Phase1VerificationTest` (`InvalidClaimException \| IllegalArgumentException`) | — |
| Exception Propagation (`throw` / `throws`) | `ValidationUtil`, `BaseDAO` / `*DAO` (`StorageException`), `AuthService`, `ClaimService`, `MatchingService` | `src/demos/ExceptionPropagationDemo.java` |
| Input Validation & Test Cases | `ValidationUtil.java` (`validateItem`, `parseDateStrict`, `validateEmail`, `validatePhone`, `validatePlainPassword`, `validateClaimProof`); 4 suites in `src/demos/` | — |

---

## Lectures 16–25: Collections Framework

| Syllabus Topic | Core Application Implementation | Standalone Demo |
|---|---|---|
| `ArrayList` | `CampusDataCache.lostItems` / `foundItems`, `CsvHandler.CsvImportResult.items`, all DAO internal lists & `findAll()` | — |
| `LinkedList` | `CampusDataCache.notificationHistory` (`LinkedList<Notification>`) and `pendingClaimsQueue` (`Queue` backed by `LinkedList`) | — |
| `HashSet` | `CampusDataCache.activeReportKeys`, `MatchingService.jaccardTokenOverlap()`, `ConsoleApp.handleFindMatches()` | — |
| `LinkedHashSet` | `CampusDataCache.categories` (preserves insertion order) | — |
| `TreeSet` | `CampusDataCache.sortedLocations` (case-insensitive sorted unique campus locations) | — |
| `HashMap` | `CampusDataCache.lostById` / `foundById`, `ConsoleApp.handleFindMatches()` | — |
| `LinkedHashMap` | `CampusDataCache.getDashboardSummary()`, `InMemoryItemRepository.storage`, `TokenConfigParser.parseConfigFile()` | — |
| `TreeMap` | `CampusDataCache.getCategoryCounts()` (sorted category frequencies) | — |
| `Queue` & `Deque` | `CampusDataCache.pendingClaimsQueue` (`Queue<Claim>`), `CampusDataCache.recentActivities` (`Deque<String>` via `ArrayDeque`) | — |
| `PriorityQueue` | `CampusDataCache.matchPriorityQueue` (`PriorityQueue<MatchResult>`) ordering highest score first | — |
| `Iterator` & `ListIterator` | `CampusDataCache.pruneMatchesBelowThreshold()` uses `Iterator.remove()` | `src/demos/ListIteratorDemo.java` |
| `Comparable` & `Comparator` | `CampusItem.compareTo()`, `MatchResult.compareTo()`; `CampusDataCache.BY_CATEGORY_THEN_DATE`, `BY_NAME` | — |
| `Collections` utility methods | `Collections.sort()`, `Collections.reverse()`, `Collections.frequency()`, `Collections.max()`, `Collections.synchronizedList()` | — |

---

## Lectures 26–33: Multithreading & Concurrency

| Syllabus Topic | Core Application Implementation | Standalone Demo |
|---|---|---|
| `Thread` & `Runnable` | `BackgroundMatcherThread extends Thread`, `NotificationConsumerThread extends Thread`, `DashboardStatsTask implements Runnable`, `NotificationProducerTask implements Runnable` | `src/demos/ThreadLifecycleAndRaceDemo.java` |
| `start()` vs `run()`, `sleep()`, `join()`, `interrupt()` | `ThreadCoordinator` (`start()`, `join(timeout)`, `interrupt()`), `BackgroundMatcherThread.requestCancel()`, `ConsoleApp.handleAdminDashboardAndBackup()` | `ThreadLifecycleAndRaceDemo.java` |
| Thread Lifecycle, Daemon Threads, Priorities | `NotificationConsumerThread(..., daemon=true)`, `BackgroundMatcherThread.setPriority(Thread.NORM_PRIORITY)` | `ThreadLifecycleAndRaceDemo.java` |
| Race Conditions, Critical Sections, `synchronized`, Intrinsic Locks | `BackgroundMatcherThread.MATCH_LOCK`, `CampusDataCache` & `*DAO` `synchronized` methods, `ActivityLogger.log()`, `NotificationBroker` | `ThreadLifecycleAndRaceDemo.java` |
| Atomicity & Visibility (`volatile`) | `BackgroundMatcherThread.matchingRunning` & `cancelled`, `NotificationBroker.shutdownRequested`, `DashboardStatsTask.snapshot` | — |
| `wait()`, `notifyAll()`, Producer-Consumer | `NotificationBroker.publish()`, `take()`, `requestShutdown()`, `NotificationProducerTask` + `NotificationConsumerThread` | — |

---

## Lectures 34–42: Persistence Architecture Note (File Handling replacing JDBC)

- The active console application replaces JDBC/MySQL with Core Java UTF-8 file persistence in `src/dao/BaseDAO.java` and `data/store/*.dat` so the project runs standalone with zero external JARs or MySQL server setup. Legacy JDBC/MySQL SQL scripts (`sql/schema.sql`, `sql/setup_user.sql`) and the archived Swing+JDBC prototype (`backup_swing_mysql/`) remain in the repository for reference.

---

## Lectures 43–46: Lambda Expressions & Stream API

| Syllabus Topic | Core Application Implementation | Standalone Demo |
|---|---|---|
| Lambda Expressions & Functional Interfaces | `ItemStreamService.ItemFilterRule<T>` (`@FunctionalInterface`), lambdas in `ConsoleApp` (`handleViewSearchLostItems`, notification handler, `DashboardStatsTask` callbacks) | — |
| Method References | `CampusItem::getCategory`, `CampusItem::getEventDate`, `Objects::nonNull`, `rule::test` | — |
| `filter()`, `map()`, `sorted()`, `distinct()`, `limit()`, `skip()`, `collect()`, `groupingBy()` | `ItemStreamService.java`, `ReportService.java` | — |
| Lazy Evaluation | — | `src/demos/StreamLazyEvaluationDemo.java` |

---

## Lectures 47–48: Generics

| Syllabus Topic | Core Application Implementation | Standalone Demo |
|---|---|---|
| Generic Classes & Interfaces | `ServiceResponse<T>`, `Repository<T extends CampusItem>`, `InMemoryItemRepository<T extends CampusItem>`, `CsvHandler.CsvImportResult<T>`, `ItemStreamService.ItemFilterRule<T>` | — |
| Generic Methods & Diamond Operator `<>` | `GenericCollectionUtils.<T>filterList()`, `new ArrayList<>()`, `new ServiceResponse<>()` | — |
| Bounded Types & Wildcards (`? extends`, `? super`) | `Repository<T extends CampusItem>`, `GenericCollectionUtils.extractSummaries(List<? extends CampusItem>)`, `copyLostItems(List<? super LostItem>, List<LostItem>)`, `ItemStreamService.getDistinctCategories(List<? extends CampusItem>)` | — |

---

## Lectures 49–54: File Handling & Collections Integration

| Syllabus Topic | Core Application Implementation | Standalone Demo |
|---|---|---|
| Byte Streams (`FileInputStream`, `FileOutputStream`) | `ByteStreamBackupUtil.backupFile()` (wired into Admin Option `6` in `ConsoleApp`) | — |
| Character Streams (`FileReader`, `FileWriter`, `BufferedReader`, `BufferedWriter`) | `BaseDAO`, `CsvHandler`, `ReportFileExporter`, `ActivityLogger` | — |
| `StreamTokenizer` | `TokenConfigParser.parseConfigFile()` | — |
| CSV Read/Write, Validation, Collection Import/Export, `try-with-resources` | `CsvHandler` (`ArrayList<T>` + row errors), `BaseDAO` | `ComprehensiveVerificationTest.java` |
