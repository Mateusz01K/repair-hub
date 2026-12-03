package com.repairhub.workorder;

import java.util.EnumSet;
import java.util.Set;

/**
 * Life cycle of a work order.
 *
 * <pre>
 * NEW -> DIAGNOSING -> WAITING_FOR_APPROVAL -> IN_PROGRESS <-> WAITING_FOR_PARTS
 * IN_PROGRESS -> TESTING -> READY_FOR_PICKUP -> CLOSED
 * TESTING -> IN_PROGRESS (test failed)
 * any state except CLOSED -> CANCELLED
 * </pre>
 */
public enum WorkOrderStatus {
    NEW,
    DIAGNOSING,
    WAITING_FOR_APPROVAL,
    IN_PROGRESS,
    WAITING_FOR_PARTS,
    TESTING,
    READY_FOR_PICKUP,
    CLOSED,
    CANCELLED;

    public Set<WorkOrderStatus> allowedTransitions() {
        Set<WorkOrderStatus> next = switch (this) {
            case NEW -> EnumSet.of(DIAGNOSING);
            case DIAGNOSING -> EnumSet.of(WAITING_FOR_APPROVAL);
            case WAITING_FOR_APPROVAL -> EnumSet.of(IN_PROGRESS);
            case IN_PROGRESS -> EnumSet.of(WAITING_FOR_PARTS, TESTING);
            case WAITING_FOR_PARTS -> EnumSet.of(IN_PROGRESS);
            case TESTING -> EnumSet.of(IN_PROGRESS, READY_FOR_PICKUP);
            case READY_FOR_PICKUP -> EnumSet.of(CLOSED);
            case CLOSED, CANCELLED -> EnumSet.noneOf(WorkOrderStatus.class);
        };
        if (this != CLOSED && this != CANCELLED) {
            next.add(CANCELLED);
        }
        return next;
    }

    public boolean canMoveTo(WorkOrderStatus target) {
        return allowedTransitions().contains(target);
    }

    public boolean isFinished() {
        return this == CLOSED || this == CANCELLED;
    }

    /** Orders in these states no longer count as overdue. */
    public boolean isWorkDone() {
        return this == READY_FOR_PICKUP || isFinished();
    }
}
