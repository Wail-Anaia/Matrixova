package com.matrixova.attendance.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class QrCheckInRequest {

    @NotBlank(message = "QR token is required")
    private String qrToken;

    @NotNull(message = "Branch ID is required")
    private UUID branchId;

    private String notes;
}
