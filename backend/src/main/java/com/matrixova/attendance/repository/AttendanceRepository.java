package com.matrixova.attendance.repository;

import com.matrixova.attendance.domain.Attendance;
import com.matrixova.attendance.domain.AttendanceStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface AttendanceRepository extends JpaRepository<Attendance, UUID>, JpaSpecificationExecutor<Attendance> {

    Optional<Attendance> findByOrganizationIdAndId(UUID organizationId, UUID id);

    Optional<Attendance> findTopByOrganizationIdAndCustomerIdAndStatusAndCheckOutTimeIsNullOrderByCheckInTimeDesc(
        UUID organizationId, UUID customerId, AttendanceStatus status);

    Optional<Attendance> findTopByOrganizationIdAndCustomerIdAndStatusOrderByCheckInTimeDesc(
        UUID organizationId, UUID customerId, AttendanceStatus status);

    long countByOrganizationIdAndBranchIdAndStatusAndCheckOutTimeIsNull(
        UUID organizationId, UUID branchId, AttendanceStatus status);

    List<Attendance> findByOrganizationIdAndBranchIdAndStatusAndCheckOutTimeIsNullOrderByCheckInTimeDesc(
        UUID organizationId, UUID branchId, AttendanceStatus status);

    List<Attendance> findByOrganizationIdAndStatusAndCheckOutTimeIsNullOrderByCheckInTimeDesc(
        UUID organizationId, AttendanceStatus status);

    @Query("SELECT COUNT(a) FROM Attendance a WHERE a.organizationId = :orgId AND a.customerId = :customerId AND a.status = 'APPROVED' AND a.checkInTime >= :since")
    long countRecentApprovedScans(
        @Param("orgId") UUID orgId,
        @Param("customerId") UUID customerId,
        @Param("since") Instant since
    );
}
