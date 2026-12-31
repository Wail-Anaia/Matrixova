package com.matrixova.billing.provider.dto;

import com.matrixova.billing.domain.PaymentMethod;
import lombok.*;

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PaymentExecutionRequest {
    private UUID organizationId;
    private UUID invoiceId;
    private UUID customerId;
    private BigDecimal amount;
    private String currency;
    private PaymentMethod paymentMethod;
    private String idempotencyKey;
    private String customerEmail;
    private String description;
    private Map<String, Object> metadata;
}
