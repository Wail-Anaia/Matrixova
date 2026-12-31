package com.matrixova.attendance.domain;

import com.matrixova.shared.domain.TenantBaseEntity;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "attendances", indexes = {
    @Index(name = "idx_attendances_org_time", columnList = "organization_id, check_in_time"),
    @Index(name = "idx_attendances_cust_time", columnList = "customer_id, check_in_time")
})
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Attendance extends TenantBaseEntity {

    @Column(name = "branch_id", nullable = false)
    private UUID branchId;

    @Column(name = "customer_id", nullable = false)
    private UUID customerId;

    @Column(name = "subscription_id")
    private UUID subscriptionId;

    @Builder.Default
    @Column(name = "check_in_time", nullable = false)
    private Instant checkInTime = Instant.now();

    @Column(name = "check_out_time")
    private Instant checkOutTime;

    @Enumerated(EnumType.STRING)
    @Column(name = "method", nullable = false, length = 50)
    private AttendanceMethod method;

    @Column(name = "verified_by_user_id")
    private UUID verifiedByUserId;

    @Enumerated(EnumType.STRING)
    @Builder.Default
    @Column(name = "status", nullable = false, length = 50)
    private AttendanceStatus status = AttendanceStatus.APPROVED;

    @Column(name = "rejection_reason", columnDefinition = "TEXT")
    private String rejectionReason;

    public boolean isOpen() {
        return this.status == AttendanceStatus.APPROVED && this.checkOutTime == null;
    }

    public void checkout(Instant checkoutTime) {
        this.checkOutTime = checkoutTime != null ? checkoutTime : Instant.now();
    }
}
