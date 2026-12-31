package com.matrixova.billing.provider.dto;

import com.matrixova.billing.domain.PaymentAttemptStatus;
import lombok.*;

import java.time.Instant;
import java.util.Map;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PaymentExecutionResult {
    private boolean successful;
    private PaymentAttemptStatus status;
    private String transactionId;
    private String gatewayName;
    private String errorCode;
    private String errorMessage;
    private String rawResponse;
    private String receiptUrl;
    private Instant executedAt;
    private Map<String, Object> gatewayMetadata;

    public static PaymentExecutionResult success(String gatewayName, String transactionId, String receiptUrl, String rawResponse) {
        return PaymentExecutionResult.builder()
            .successful(true)
            .status(PaymentAttemptStatus.SUCCESS)
            .gatewayName(gatewayName)
            .transactionId(transactionId)
            .receiptUrl(receiptUrl)
            .rawResponse(rawResponse)
            .executedAt(Instant.now())
            .build();
    }

    public static PaymentExecutionResult failed(String gatewayName, String errorCode, String errorMessage, String rawResponse) {
        return PaymentExecutionResult.builder()
            .successful(false)
            .status(PaymentAttemptStatus.FAILURE)
            .gatewayName(gatewayName)
            .errorCode(errorCode)
            .errorMessage(errorMessage)
            .rawResponse(rawResponse)
            .executedAt(Instant.now())
            .build();
    }
}
