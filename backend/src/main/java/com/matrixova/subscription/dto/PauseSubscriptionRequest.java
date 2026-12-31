package com.matrixova.subscription.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PauseSubscriptionRequest {

    @NotNull(message = "Freeze start date is required")
    private LocalDate freezeStartDate;

    private LocalDate freezeEndDate;

    @Min(value = 1, message = "Freeze duration days must be at least 1")
    private Integer freezeDays;

    private String reason;
}
