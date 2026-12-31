package com.matrixova.attendance.repository;

import com.matrixova.attendance.domain.Attendance;
import com.matrixova.attendance.domain.AttendanceMethod;
import com.matrixova.attendance.domain.AttendanceStatus;
import org.springframework.data.jpa.domain.Specification;

import java.time.Instant;
import java.util.UUID;

public class AttendanceSpecifications {

    public static Specification<Attendance> forOrganization(UUID organizationId) {
        return (root, query, cb) -> cb.equal(root.get("organizationId"), organizationId);
    }

    public static Specification<Attendance> withCustomerId(UUID customerId) {
        return (root, query, cb) -> customerId == null ? null : cb.equal(root.get("customerId"), customerId);
    }

    public static Specification<Attendance> withBranchId(UUID branchId) {
        return (root, query, cb) -> branchId == null ? null : cb.equal(root.get("branchId"), branchId);
    }

    public static Specification<Attendance> withStatus(AttendanceStatus status) {
        return (root, query, cb) -> status == null ? null : cb.equal(root.get("status"), status);
    }

    public static Specification<Attendance> withMethod(AttendanceMethod method) {
        return (root, query, cb) -> method == null ? null : cb.equal(root.get("method"), method);
    }

    public static Specification<Attendance> checkInFrom(Instant fromTime) {
        return (root, query, cb) -> fromTime == null ? null : cb.greaterThanOrEqualTo(root.get("checkInTime"), fromTime);
    }

    public static Specification<Attendance> checkInTo(Instant toTime) {
        return (root, query, cb) -> toTime == null ? null : cb.lessThanOrEqualTo(root.get("checkInTime"), toTime);
    }

    public static Specification<Attendance> isOpen() {
        return (root, query, cb) -> cb.and(
            cb.equal(root.get("status"), AttendanceStatus.APPROVED),
            cb.isNull(root.get("checkOutTime"))
        );
    }
}
