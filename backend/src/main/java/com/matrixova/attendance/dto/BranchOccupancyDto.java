package com.matrixova.attendance.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BranchOccupancyDto {

    private UUID branchId;
    private String branchName;
    private String branchCode;
    private int capacity;
    private long currentOccupancy;
    private double occupancyRatePercentage;

    @com.fasterxml.jackson.annotation.JsonProperty("isCapacityExceeded")
    private boolean isCapacityExceeded;
}
