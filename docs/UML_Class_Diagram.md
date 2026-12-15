# UML Class Diagram

Derived directly from the implemented Java classes and interfaces in `src/models/`, `src/generics/`, `src/dao/`, `src/services/`, `src/threads/`, `src/filehandling/`, and `src/console/`.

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
        -LocalDateTime createdAt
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
        -LocalDate eventDate
        -ItemStatus status
        -LocalDateTime createdAt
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
    class PublicFoundItemView {
        -int foundId
        -String itemName
        -String category
        -String approximateLocation
        -LocalDate foundDate
        -ItemStatus status
        +fromFoundItem(FoundItem item)$ PublicFoundItemView
        +matchesKeyword(String keyword) boolean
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
    Searchable <|.. PublicFoundItemView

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

## 2. Services, DAOs, Generics & Console Wiring

```mermaid
classDiagram
    class BaseDAO {
        <<abstract>>
        #File storageFile
        #readAllLines() List~String~
        #writeAllLines(List~String~ lines) void
        #joinCells(String... values) String
        #splitCells(String line) List~String~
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

    class ConsoleApp {
        -Scanner scanner
        -CampusDataCache cache
        -AuthService authService
        -ItemService itemService
        -MatchingService matchingService
        -ClaimService claimService
        -ItemStreamService streamService
        -ReportService reportService
        -CsvHandler csvHandler
        -ReportFileExporter reportExporter
        -ByteStreamBackupUtil backupUtil
        -ActivityLogger activityLogger
        -ThreadCoordinator threadCoordinator
        +run() void
    }

    ConsoleApp --> AuthService
    ConsoleApp --> ItemService
    ConsoleApp --> MatchingService
    ConsoleApp --> ClaimService
    ConsoleApp --> ItemStreamService
    ConsoleApp --> ReportService
    ConsoleApp --> ThreadCoordinator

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
    ClaimService --> UserDAO
```
