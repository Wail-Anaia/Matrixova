package com.matrixova.attendance.event;

import com.matrixova.attendance.domain.AttendanceStatus;
import lombok.Builder;

import java.time.Instant;
import java.util.UUID;

@Builder
public record AttendanceEvent(
    AttendanceEventType eventType,
    UUID organizationId,
    UUID branchId,
    UUID attendanceId,
    UUID customerId,
    String customerNumber,
    String customerName,
    AttendanceStatus status,
    String rejectionReason,
    Instant timestamp
) {
    public enum AttendanceEventType {
        CHECK_IN,
        CHECK_OUT,
        ACCESS_DENIED,
        CAPACITY_UPDATED
    }
}
