package com.repairhub.workorder;

import static com.repairhub.workorder.WorkOrderStatus.*;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;

class WorkOrderStatusTest {

    static Stream<Arguments> allowed() {
        return Stream.of(
                Arguments.of(NEW, DIAGNOSING),
                Arguments.of(DIAGNOSING, WAITING_FOR_APPROVAL),
                Arguments.of(WAITING_FOR_APPROVAL, IN_PROGRESS),
                Arguments.of(IN_PROGRESS, WAITING_FOR_PARTS),
                Arguments.of(WAITING_FOR_PARTS, IN_PROGRESS),
                Arguments.of(IN_PROGRESS, TESTING),
                Arguments.of(TESTING, IN_PROGRESS),
                Arguments.of(TESTING, READY_FOR_PICKUP),
                Arguments.of(READY_FOR_PICKUP, CLOSED));
    }

    static Stream<Arguments> forbidden() {
        return Stream.of(
                Arguments.of(NEW, IN_PROGRESS),
                Arguments.of(NEW, CLOSED),
                Arguments.of(DIAGNOSING, TESTING),
                Arguments.of(WAITING_FOR_PARTS, TESTING),
                Arguments.of(IN_PROGRESS, READY_FOR_PICKUP),
                Arguments.of(TESTING, CLOSED),
                Arguments.of(READY_FOR_PICKUP, IN_PROGRESS),
                Arguments.of(CLOSED, NEW),
                Arguments.of(CANCELLED, NEW),
                Arguments.of(NEW, NEW));
    }

    @ParameterizedTest(name = "{0} -> {1} is allowed")
    @MethodSource("allowed")
    void allowedTransitions(WorkOrderStatus from, WorkOrderStatus to) {
        assertThat(from.canMoveTo(to)).isTrue();
    }

    @ParameterizedTest(name = "{0} -> {1} is forbidden")
    @MethodSource("forbidden")
    void forbiddenTransitions(WorkOrderStatus from, WorkOrderStatus to) {
        assertThat(from.canMoveTo(to)).isFalse();
    }

    @ParameterizedTest
    @EnumSource(value = WorkOrderStatus.class, names = {"CLOSED", "CANCELLED"}, mode = EnumSource.Mode.EXCLUDE)
    void everyOpenStateCanBeCancelled(WorkOrderStatus status) {
        assertThat(status.canMoveTo(CANCELLED)).isTrue();
    }

    @Test
    void finishedStatesAreTerminal() {
        assertThat(CLOSED.allowedTransitions()).isEmpty();
        assertThat(CANCELLED.allowedTransitions()).isEmpty();
    }

    @Test
    void readyForPickupIsNotOverdueAnymore() {
        assertThat(READY_FOR_PICKUP.isWorkDone()).isTrue();
        assertThat(TESTING.isWorkDone()).isFalse();
    }
}
