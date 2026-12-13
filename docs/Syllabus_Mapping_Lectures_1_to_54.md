# Syllabus Mapping — Programming in Java (Lectures 1–54)

This mapping traces every topic from **Lectures 1–54** to its actual implementation in the repository, clearly distinguishing **Core Application Code** from **Standalone Viva Demonstrations (`src/demos/`)**.

---

## Lectures 1–5: Object-Oriented Programming

| Syllabus Topic | Core Application Implementation (File & Method/Symbol) | Standalone Demo (if any) |
|---|---|---|
| Classes & Objects | `src/models/User.java`, `Student.java`, `Admin.java`, `LostItem.java`, `FoundItem.java`, `MatchResult.java`, `Claim.java`, `Notification.java` | `src/demos/Phase1VerificationTest.java` |
| Methods & Constructors | Overloaded constructors in `User`, `CampusItem`, `LostItem`, `FoundItem`, `MatchResult`, `Claim`, `Notification` | `Phase1VerificationTest.testOopAndPolymorphism()` |
| `this` keyword | Constructor chaining `this(...)` and field assignment in `User.java`, `CampusItem.java`, `Claim.java` | — |
| `static` variables & methods | `User.activeSessionUserCount`, `User.getActiveSessionUserCount()`, `CampusItem.totalCreatedInstances`, `MatchLevel.fromScore()`, `MatchingService.WEIGHT_*` | `Phase1VerificationTest.testOopAndPolymorphism()` |
| Inheritance | `Student` and `Admin` extend `User`; `LostItem` and `FoundItem` extend `CampusItem`; all DAOs extend `BaseDAO` | — |
| Method Overriding | `Student`/`Admin.getDashboardTitle()`, `canVerifyClaims()`, `generateSummary()`; `LostItem`/`FoundItem.getReportType()`, `generateSummary()` | — |
| Method Overloading | `CampusItem.matchesKeyword(String)` & `matchesKeyword(String, boolean)`; `MatchingService.calculateScore(LostItem, FoundItem)` & `calculateScore(LostItem, FoundItem, boolean)` | — |
| Runtime Polymorphism | `User[]` and `CampusItem[]` dispatch; `UserDAO.mapRowToUser()` returning `Student` or `Admin` as `User`; `RefreshablePanel` in `MainPortalFrame` | `Phase1VerificationTest.testOopAndPolymorphism()` |
| Abstract Classes & Interfaces | Abstract `User`, `CampusItem`, `BaseDAO`; interfaces `Searchable`, `Reportable`, `Verifiable`, `Repository<T>`, `RefreshablePanel` | — |
| Encapsulation & Modelling | Private fields with validated getters/setters across all classes in `src/models/` | — |

---

## Lectures 6–9: Arrays, Strings & Wrapper Classes

| Syllabus Topic | Core Application Implementation | Standalone Demo |
|---|---|---|
| Multidimensional Arrays | `ReportService.buildCategoryStatusMatrix()` (`int[][]` category × status); `ReportsAnalyticsPanel` table rows | — |
| String Immutability & String Pool | Used throughout `ValidationUtil` and `MatchingService` | `src/demos/StringPoolAndImmutabilityDemo.java` (`==` vs `.equals()` vs `.intern()`, concat immutability) |
| String Comparison & Searching | `equalsIgnoreCase()`, `contains()`, `compareToIgnoreCase()` in `CampusItem.matchesKeyword()`, `MatchingService`, `ItemStreamService` | — |
| String Manipulation & Formatting | `trim()`, `toLowerCase()`, `replaceAll()`, `split()` in `MatchingService.normalize()`; `substring()` in `NotificationDAO.insert()`; `String.format()` in `ReportService`, `MatchResult`, `Claim`, `ActivityLogger` | — |
| `StringBuilder` & `StringBuffer` | `StringBuilder` in `ReportService.generateFormattedRecoveryReport()`, `MatchingService.explainScore()`, `CsvHandler.parseCsvLine()`, `PasswordUtil`; `StringBuffer` in `ReportService.sessionAuditBuffer` & `ActivityLogger.memoryLog` | `StringPoolAndImmutabilityDemo.java` |
| Wrapper Classes (`Integer`, `Double`, `Boolean`) | `MatchResult` (`Integer matchId/lostId/foundId`, `Double matchScore`, `Boolean adminReviewed`); `Claim` (`Integer lostId/reviewedBy`); `FoundItem` (`Boolean handedToSecurity`); `Notification` (`Boolean read`); `CampusDataCache.getDashboardSummary()` | — |

---

## Lectures 10–15: Exception Handling & Integrated Coding

| Syllabus Topic | Core Application Implementation | Standalone Demo |
|---|---|---|
| Checked & Unchecked Exceptions | Checked: `InvalidItemException`, `UserNotFoundException`, `DuplicateReportException`, `InvalidClaimException`, `DatabaseException` (`src/exceptions/`); Unchecked: `IllegalArgumentException` in `ValidationUtil.validateEmail()`, `PasswordUtil` | `src/demos/ExceptionPropagationDemo.java` |
| `try`, `catch`, `finally` | `PasswordUtil.pbkdf2()` (`finally` clears char array); `Phase2VerificationTest`/`Phase3VerificationTest`/`Phase4VerificationTest` cleanup `finally` blocks | `Phase1VerificationTest.testExceptionsAndValidation()` |
| Multi-catch | `PasswordUtil.pbkdf2()` (`NoSuchAlgorithmException | InvalidKeySpecException`); `Phase1VerificationTest` (`InvalidClaimException | IllegalArgumentException`) | — |
| Exception Propagation (`throw` / `throws`) | `ValidationUtil`, all `*DAO` classes (`throw wrapSqlException(...)`), `AuthService`, `ClaimService`, `MatchingService` | `src/demos/ExceptionPropagationDemo.java` (`layerOne -> layerTwo -> layerThree`) |
| Input Validation & Test Cases | `ValidationUtil.java` (`validateItem`, `parseDateStrict`, `validateEmail`, `validateClaimProof`); verification suites `Phase1VerificationTest`..`Phase6ADemosVerificationTest` | — |

---

## Lectures 16–25: Collections Framework

| Syllabus Topic | Core Application Implementation | Standalone Demo |
|---|---|---|
| `ArrayList` | `CampusDataCache.lostItems` / `foundItems`, `CsvHandler.CsvImportResult.items`, all DAO `findAll()` methods | — |
| `LinkedList` | `CampusDataCache.notificationHistory` (`LinkedList<Notification>`) and `pendingClaimsQueue` (`Queue` backed by `LinkedList`) | — |
| `HashSet` | `CampusDataCache.activeReportKeys`, `MatchingService.jaccardTokenOverlap()` | — |
| `LinkedHashSet` | `CampusDataCache.categories` (preserves insertion order) | — |
| `TreeSet` | `CampusDataCache.sortedLocations` (case-insensitive sorted unique campus locations) | — |
| `HashMap` | `CampusDataCache.lostById` / `foundById`, `MatchesPanel.lostMap` / `foundMap` | — |
| `LinkedHashMap` | `CampusDataCache.getDashboardSummary()`, `InMemoryItemRepository.storage`, `TokenConfigParser.parseConfigFile()`, `MainPortalFrame.navButtons` | — |
| `TreeMap` | `CampusDataCache.getCategoryCounts()` (sorted category frequencies) | — |
| `Queue` & `Deque` | `CampusDataCache.pendingClaimsQueue` (`Queue<Claim>`), `CampusDataCache.recentActivities` (`Deque<String>` via `ArrayDeque`) | — |
| `PriorityQueue` | `CampusDataCache.matchPriorityQueue` (`PriorityQueue<MatchResult>`) ordering highest score first | — |
| `Iterator` & `ListIterator` | `CampusDataCache.pruneMatchesBelowThreshold()` uses `Iterator.remove()` | `src/demos/ListIteratorDemo.java` (bidirectional `hasNext`/`hasPrevious`, `set`, `add`) |
| `Comparable` & `Comparator` | `CampusItem.compareTo()`, `MatchResult.compareTo()`; `CampusDataCache.BY_CATEGORY_THEN_DATE`, `BY_NAME` | — |
| `Collections` utility methods | `Collections.sort()`, `Collections.reverse()`, `Collections.frequency()`, `Collections.max()`, `Collections.synchronizedList()` | — |

---

## Lectures 26–33: Multithreading & Concurrency

| Syllabus Topic | Core Application Implementation | Standalone Demo |
|---|---|---|
| `Thread` & `Runnable` | `BackgroundMatcherThread extends Thread`, `NotificationConsumerThread extends Thread`, `DashboardStatsTask implements Runnable`, `NotificationProducerTask implements Runnable` | `src/demos/ThreadLifecycleAndRaceDemo.java` |
| `start()` vs `run()`, `sleep()`, `join()`, `interrupt()` | `ThreadCoordinator` (`start()`, `join(timeout)`, `interrupt()`), `BackgroundMatcherThread.requestCancel()` | `ThreadLifecycleAndRaceDemo.java` (`run()` on `main` vs `start()` on worker; `sleep()`; `getState()`) |
| Thread Lifecycle, Daemon Threads, Priorities | `NotificationConsumerThread(..., daemon=true)`, `BackgroundMatcherThread.setPriority(Thread.NORM_PRIORITY)` | `ThreadLifecycleAndRaceDemo.java` (`NEW -> RUNNABLE -> TIMED_WAITING -> TERMINATED`) |
| Race Conditions, Critical Sections, `synchronized`, Intrinsic Locks | `BackgroundMatcherThread.MATCH_LOCK`, `CampusDataCache` `synchronized` methods, `ActivityLogger.log()`, `NotificationBroker` | `ThreadLifecycleAndRaceDemo.java` (unsynchronized vs `synchronized` counter) |
| Atomicity & Visibility (`volatile`) | `BackgroundMatcherThread.matchingRunning` & `cancelled`, `NotificationBroker.shutdownRequested`, `DashboardStatsTask.snapshot` | — |
| `wait()`, `notify()`, `notifyAll()`, Producer-Consumer | `NotificationBroker.publish()`, `take()`, `requestShutdown()` (`wait()` + `notifyAll()`), `NotificationProducerTask` + `NotificationConsumerThread` | — |
| Swing EDT Safety | `SwingUtilities.invokeLater()` in `Main.java` and `DashboardPanel`; `SwingWorker` in `UiTheme.runAsync()` | — |

---

## Lectures 34–42: JDBC & Database Programming

| Syllabus Topic | Core Application Implementation | Standalone Demo |
|---|---|---|
| RDBMS, JDBC Architecture, Drivers, URL, `DriverManager`, `Connection` | `src/database/DBConnection.java` (`com.mysql.cj.jdbc.Driver`, `DriverManager.getConnection()`, `loadConfig()`, `testConnection()`) | — |
| `Statement` vs `PreparedStatement` | `PreparedStatement` with `?` parameter binding in `UserDAO`, `LostItemDAO`, `FoundItemDAO`, `MatchDAO`, `ClaimDAO`, `NotificationDAO`; `Statement.RETURN_GENERATED_KEYS` | `src/demos/StatementVsPreparedStatementDemo.java` (static `Statement` vs SQLi-safe `PreparedStatement`) |
| `executeQuery()`, `executeUpdate()`, CRUD, `ResultSet`, Typed Getters, Object Mapping, `try-with-resources` | All 6 DAO classes in `src/dao/` + `BaseDAO` | `Phase2VerificationTest.java`, `Phase3VerificationTest.java` |

---

## Lectures 43–46: Lambda Expressions & Stream API

| Syllabus Topic | Core Application Implementation | Standalone Demo |
|---|---|---|
| Lambda Expressions & Functional Interfaces | `ItemStreamService.ItemFilterRule<T>` (`@FunctionalInterface`), `UiTheme.SwingTask<T>`, `StatementBinder`, action listeners in `src/gui/` | — |
| Method References | `CampusItem::getCategory`, `CampusItem::getEventDate`, `rule::test`, `statusLabel::setText`, `context::shutdown` | — |
| `filter()`, `map()`, `sorted()`, `distinct()`, `limit()`, `skip()`, `collect()`, `groupingBy()` | `ItemStreamService.java` (`filterByCategory`, `searchByLocation`, `sortByDateNewestFirst`, `getDistinctCategories`, `getPaginatedItems`, `getHighConfidenceMatches`, `countByCategory`) | — |
| Lazy Evaluation | — | `src/demos/StreamLazyEvaluationDemo.java` (proves zero intermediate calls before terminal `findFirst()` and short-circuiting) |

---

## Lectures 47–48: Generics

| Syllabus Topic | Core Application Implementation | Standalone Demo |
|---|---|---|
| Generic Classes & Interfaces | `ServiceResponse<T>`, `Repository<T extends CampusItem>`, `InMemoryItemRepository<T extends CampusItem>`, `CsvHandler.CsvImportResult<T>`, `ItemStreamService.ItemFilterRule<T>` | — |
| Generic Methods & Diamond Operator `<>` | `GenericCollectionUtils.<T>filterList()`, `UiTheme.<T>runAsync()`, `new ArrayList<>()`, `new ServiceResponse<>()` | — |
| Bounded Types & Wildcards (`? extends`, `? super`) | `Repository<T extends CampusItem>`, `GenericCollectionUtils.extractSummaries(List<? extends CampusItem>)`, `copyLostItems(List<? super LostItem>, List<LostItem>)`, `ItemStreamService.getDistinctCategories(List<? extends CampusItem>)` | — |

---

## Lectures 49–54: File Handling & Collections Integration

| Syllabus Topic | Core Application Implementation | Standalone Demo |
|---|---|---|
| Byte Streams (`FileInputStream`, `FileOutputStream`) | `ByteStreamBackupUtil.backupFile()`, `DBConnection.loadConfig()` (`FileInputStream`) | — |
| Character Streams (`FileReader`, `FileWriter`, `BufferedReader`, `BufferedWriter`) | `CsvHandler`, `ReportFileExporter`, `ActivityLogger` | — |
| `StreamTokenizer` | `TokenConfigParser.parseConfigFile()` | — |
| CSV Read/Write, Validation, Collection Import/Export, `try-with-resources` | `CsvHandler.exportLostItems()`, `exportFoundItems()`, `importLostItems()`, `importFoundItems()` (parses into `ArrayList<T>` with row error collection) | `Phase4VerificationTest.java` |
