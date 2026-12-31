package com.matrixova.attendance.dto;

import com.matrixova.attendance.domain.AttendanceMethod;
import com.matrixova.attendance.domain.AttendanceStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AttendanceResponseDto {

    private UUID id;
    private UUID organizationId;
    private UUID branchId;
    private String branchName;
    private UUID customerId;
    private String customerNumber;
    private String customerName;
    private String customerPhotoUrl;
    private UUID subscriptionId;
    private String planName;
    private Instant checkInTime;
    private Instant checkOutTime;
    private AttendanceMethod method;
    private AttendanceStatus status;
    private String rejectionReason;

    @com.fasterxml.jackson.annotation.JsonProperty("isOpen")
    private boolean isOpen;
}
