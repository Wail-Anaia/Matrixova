package com.matrixova.billing.provider.dto;

import lombok.*;

import java.time.Instant;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RefundExecutionResult {
    private boolean successful;
    private String refundTransactionId;
    private String gatewayName;
    private String errorCode;
    private String errorMessage;
    private String rawResponse;
    private Instant executedAt;

    public static RefundExecutionResult success(String gatewayName, String refundTransactionId, String rawResponse) {
        return RefundExecutionResult.builder()
            .successful(true)
            .gatewayName(gatewayName)
            .refundTransactionId(refundTransactionId)
            .rawResponse(rawResponse)
            .executedAt(Instant.now())
            .build();
    }

    public static RefundExecutionResult failed(String gatewayName, String errorCode, String errorMessage, String rawResponse) {
        return RefundExecutionResult.builder()
            .successful(false)
            .gatewayName(gatewayName)
            .errorCode(errorCode)
            .errorMessage(errorMessage)
            .rawResponse(rawResponse)
            .executedAt(Instant.now())
            .build();
    }
}
