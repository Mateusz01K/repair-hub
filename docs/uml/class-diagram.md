# Domain model

```mermaid
classDiagram
    direction LR

    class Customer {
        Long id
        String fullName
        String email
        String phone
        String companyName
    }
    class Device {
        Long id
        DeviceType type
        String brand
        String model
        String serialNumber
        label() String
    }
    class Technician {
        Long id
        String fullName
        String email
        Specialization specialization
        TechnicianRole role
        boolean active
    }
    class WorkOrder {
        Long id
        String number
        WorkOrderKind kind
        String title
        WorkOrderStatus status
        Priority priority
        BigDecimal estimatedCost
        BigDecimal finalCost
        LocalDate dueDate
        isOverdue() boolean
    }
    class WorkOrderStatus {
        <<enumeration>>
        NEW
        DIAGNOSING
        WAITING_FOR_APPROVAL
        IN_PROGRESS
        WAITING_FOR_PARTS
        TESTING
        READY_FOR_PICKUP
        CLOSED
        CANCELLED
        allowedTransitions() Set
    }
    class OrderAssignment {
        String roleInOrder
        OffsetDateTime assignedAt
    }
    class WorkLogEntry {
        int minutesSpent
        String description
    }
    class Issue {
        String description
        String proposedSolution
        IssueStatus status
        String resolutionNote
    }
    class Part {
        String sku
        String name
        int stockQuantity
        int minimumQuantity
        BigDecimal unitPrice
        isLowStock() boolean
    }
    class PartUsage {
        int quantity
    }
    class DiagnosticReport {
        DiagnosticSource source
        DiagnosticResult overallResult
        String summary
        Map payload
    }
    class StatusHistoryEntry {
        WorkOrderStatus fromStatus
        WorkOrderStatus toStatus
        String comment
    }

    Customer "1" --> "*" Device : owns
    Customer "1" --> "*" WorkOrder : orders
    WorkOrder "*" --> "0..1" Device : concerns
    WorkOrder --> WorkOrderStatus
    WorkOrder "1" *-- "*" OrderAssignment : team
    OrderAssignment "*" --> "1" Technician
    WorkOrder "1" *-- "*" WorkLogEntry
    WorkLogEntry "*" --> "1" Technician : written by
    WorkOrder "1" *-- "*" Issue
    Issue "*" --> "1" Technician : reported by
    WorkOrder "1" *-- "*" PartUsage
    PartUsage "*" --> "1" Part
    WorkOrder "1" *-- "*" DiagnosticReport
    WorkOrder "1" *-- "*" StatusHistoryEntry
```
