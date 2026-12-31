package com.matrixova.billing.provider.dto;

import lombok.*;

import java.math.BigDecimal;
import java.util.UUID;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RefundExecutionRequest {
    private UUID organizationId;
    private UUID paymentId;
    private String gatewayTransactionId;
    private BigDecimal amount;
    private String currency;
    private String reason;
    private String idempotencyKey;
}
