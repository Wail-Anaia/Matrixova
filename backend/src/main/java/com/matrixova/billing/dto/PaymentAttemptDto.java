package com.matrixova.billing.dto;

import com.matrixova.billing.domain.PaymentAttemptStatus;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PaymentAttemptDto {
    private UUID id;
    private UUID paymentId;
    private UUID invoiceId;
    private String idempotencyKey;
    private String gatewayName;
    private String gatewayTransactionId;
    private BigDecimal amount;
    private String currency;
    private PaymentAttemptStatus status;
    private String errorCode;
    private String errorMessage;
    private String rawGatewayResponse;
    private Instant attemptedAt;
}
