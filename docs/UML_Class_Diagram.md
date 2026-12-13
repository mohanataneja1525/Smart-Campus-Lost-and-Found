# UML Class Diagram

Derived directly from the implemented Java classes and interfaces in `src/models/`, `src/generics/`, `src/dao/`, `src/services/`, `src/threads/`, and `src/gui/`.

---

## 1. Domain Model & Interfaces (`src/models/`)

```mermaid
classDiagram
    class Searchable {
        <<interface>>
        +matchesKeyword(String keyword) boolean
    }
    class Reportable {
        <<interface>>
        +getReportType() String
        +generateSummary() String
    }
    class Verifiable {
        <<interface>>
        +isVerified() boolean
        +markVerified(int adminUserId, String notes) void
    }
    class Comparable~T~ {
        <<interface>>
        +compareTo(T other) int
    }

    class User {
        <<abstract>>
        -int activeSessionUserCount$
        -int userId
        -String universityId
        -String fullName
        -String email
        -String passwordHash
        -UserRole role
        -String phone
        +getDashboardTitle()* String
        +canVerifyClaims()* boolean
        +generateSummary() String
    }
    class Student {
        -String department
        +getDashboardTitle() String
        +canVerifyClaims() boolean
    }
    class Admin {
        -String officeLocation
        +getDashboardTitle() String
        +canVerifyClaims() boolean
    }

    class CampusItem {
        <<abstract>>
        -int totalCreatedInstances$
        -int itemId
        -int userId
        -String itemName
        -String category
        -String description
        -String location
        -Date eventDate
        -ItemStatus status
        +matchesKeyword(String keyword) boolean
        +matchesKeyword(String keyword, boolean searchDescription) boolean
        +compareTo(CampusItem other) int
    }
    class LostItem {
        -String distinctiveMarks
        +getReportType() String
    }
    class FoundItem {
        -String storageLocation
        -Boolean handedToSecurity
        +getReportType() String
    }

    class MatchResult {
        -Integer matchId
        -Integer lostId
        -Integer foundId
        -Double matchScore
        -MatchLevel matchLevel
        -Boolean adminReviewed
        +compareTo(MatchResult other) int
        +generateSummary() String
    }
    class Claim {
        -int claimId
        -Integer lostId
        -int foundId
        -int claimantId
        -String proofDescription
        -ClaimStatus status
        -Integer reviewedBy
        -String reviewNotes
        +isVerified() boolean
        +markVerified(int adminUserId, String notes) void
        +markRejected(int adminUserId, String notes) void
    }
    class Notification {
        -int notificationId
        -int userId
        -String message
        -Boolean read
        +generateSummary() String
    }

    Reportable <|.. User
    User <|-- Student
    User <|-- Admin

    Searchable <|.. CampusItem
    Reportable <|.. CampusItem
    Comparable <|.. CampusItem
    CampusItem <|-- LostItem
    CampusItem <|-- FoundItem

    Reportable <|.. MatchResult
    Comparable <|.. MatchResult

    Verifiable <|.. Claim
    Reportable <|.. Claim
    Reportable <|.. Notification

    User "1" --> "0..*" LostItem : reports
    User "1" --> "0..*" FoundItem : reports
    LostItem "1" --> "0..*" MatchResult : candidate
    FoundItem "1" --> "0..*" MatchResult : candidate
    FoundItem "1" --> "0..*" Claim : claimed
    User "1" --> "0..*" Claim : submits/verifies
    User "1" --> "0..*" Notification : receives
```

---

## 2. Services, DAOs, Generics & GUI Wiring

```mermaid
classDiagram
    class BaseDAO {
        <<abstract>>
        #executeInsertAndGetId(PreparedStatement ps, String entityName) int
        #existsByQuery(PreparedStatement ps) boolean
        #wrapSqlException(String action, SQLException e) DatabaseException
    }
    class UserDAO
    class LostItemDAO
    class FoundItemDAO
    class MatchDAO
    class ClaimDAO
    class NotificationDAO

    BaseDAO <|-- UserDAO
    BaseDAO <|-- LostItemDAO
    BaseDAO <|-- FoundItemDAO
    BaseDAO <|-- MatchDAO
    BaseDAO <|-- ClaimDAO
    BaseDAO <|-- NotificationDAO

    class Repository~T extends CampusItem~ {
        <<interface>>
        +save(T item) void
        +findById(int id) T
        +findAll() List~T~
        +deleteById(int id) boolean
    }
    class InMemoryItemRepository~T extends CampusItem~
    class ServiceResponse~T~

    Repository <|.. InMemoryItemRepository

    class AppContext {
        -CampusDataCache cache
        -AuthService authService
        -ItemService itemService
        -MatchingService matchingService
        -ClaimService claimService
        -ItemStreamService streamService
        -ReportService reportService
        -CsvHandler csvHandler
        -ReportFileExporter reportFileExporter
        -ActivityLogger activityLogger
        -ThreadCoordinator threadCoordinator
    }

    AppContext --> AuthService
    AppContext --> ItemService
    AppContext --> MatchingService
    AppContext --> ClaimService
    AppContext --> ItemStreamService
    AppContext --> ReportService
    AppContext --> ThreadCoordinator

    AuthService --> UserDAO
    ItemService --> LostItemDAO
    ItemService --> FoundItemDAO
    MatchingService --> LostItemDAO
    MatchingService --> FoundItemDAO
    MatchingService --> MatchDAO
    ClaimService --> ClaimDAO
    ClaimService --> FoundItemDAO
    ClaimService --> LostItemDAO
    ClaimService --> MatchDAO
    ClaimService --> NotificationDAO
```
