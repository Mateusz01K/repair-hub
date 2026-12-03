# Work order states

Implemented in `api/src/main/java/com/repairhub/workorder/WorkOrderStatus.java`.
An invalid move returns **409 Conflict**; a rule that is not met yet returns **422**.

```mermaid
stateDiagram-v2
    [*] --> NEW
    NEW --> DIAGNOSING
    DIAGNOSING --> WAITING_FOR_APPROVAL : quote sent
    WAITING_FOR_APPROVAL --> IN_PROGRESS : customer approved
    IN_PROGRESS --> WAITING_FOR_PARTS
    WAITING_FOR_PARTS --> IN_PROGRESS : parts arrived
    IN_PROGRESS --> TESTING
    TESTING --> IN_PROGRESS : test failed
    TESTING --> READY_FOR_PICKUP : needs work log entry or PASS diagnostic
    READY_FOR_PICKUP --> CLOSED : needs final cost
    CLOSED --> [*]

    NEW --> CANCELLED
    DIAGNOSING --> CANCELLED
    WAITING_FOR_APPROVAL --> CANCELLED
    IN_PROGRESS --> CANCELLED
    WAITING_FOR_PARTS --> CANCELLED
    TESTING --> CANCELLED
    READY_FOR_PICKUP --> CANCELLED
    CANCELLED --> [*]
```

Every change is stored in `status_history` with who made it and an optional comment.
CLOSED and CANCELLED orders are read-only: work log, issues, parts and diagnostics return 409.
