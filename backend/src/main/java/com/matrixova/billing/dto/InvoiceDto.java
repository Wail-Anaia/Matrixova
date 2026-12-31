package com.matrixova.billing.dto;

import com.matrixova.billing.domain.InvoiceStatus;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InvoiceDto {
    private UUID id;
    private UUID organizationId;
    private UUID customerId;
    private UUID subscriptionId;
    private String invoiceNumber;
    private InvoiceStatus status;
    private BigDecimal subtotal;
    private BigDecimal taxAmount;
    private BigDecimal discountAmount;
    private BigDecimal totalAmount;
    private BigDecimal paidAmount;
    private BigDecimal remainingBalance;
    private String currency;
    private LocalDate issueDate;
    private LocalDate dueDate;
    private LocalDate billingPeriodStart;
    private LocalDate billingPeriodEnd;
    private Instant paidAt;
    private String pdfStorageKey;
    private String notes;
    private Long version;
    private List<InvoiceItemDto> items;
    private Instant createdAt;
    private Instant updatedAt;
}
