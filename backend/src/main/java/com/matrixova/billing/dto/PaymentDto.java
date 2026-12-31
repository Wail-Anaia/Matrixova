package com.matrixova.billing.dto;

import com.matrixova.billing.domain.PaymentMethod;
import com.matrixova.billing.domain.PaymentStatus;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PaymentDto {
    private UUID id;
    private UUID organizationId;
    private UUID invoiceId;
    private UUID customerId;
    private String paymentNumber;
    private BigDecimal amount;
    private String currency;
    private PaymentMethod paymentMethod;
    private PaymentStatus status;
    private Instant paidAt;
    private String receiptUrl;
    private String notes;
    private List<PaymentAttemptDto> attempts;
    private Instant createdAt;
    private Instant updatedAt;
}
