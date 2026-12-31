package com.matrixova.billing.dto;

import lombok.*;

import java.time.LocalDate;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TriggerBillingRunRequest {
    private LocalDate targetDate;
}

