package com.matrixova.billing.dto;

import com.matrixova.billing.domain.InvoiceStatus;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InvoiceSummaryDto {
    private UUID id;
    private UUID customerId;
    private UUID subscriptionId;
    private String invoiceNumber;
    private InvoiceStatus status;
    private BigDecimal totalAmount;
    private BigDecimal paidAmount;
    private BigDecimal remainingBalance;
    private String currency;
    private LocalDate issueDate;
    private LocalDate dueDate;
}
