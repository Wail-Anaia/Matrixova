package com.matrixova.billing.dto;

import com.matrixova.billing.domain.InvoiceStatus;
import lombok.*;

import java.time.LocalDate;
import java.util.UUID;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InvoiceSearchCriteria {
    private UUID customerId;
    private UUID subscriptionId;
    private InvoiceStatus status;
    private String query;
    private LocalDate fromDate;
    private LocalDate toDate;
}
