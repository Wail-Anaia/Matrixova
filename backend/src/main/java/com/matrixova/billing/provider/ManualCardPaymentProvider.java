package com.matrixova.billing.provider;

import com.matrixova.billing.domain.PaymentMethod;
import com.matrixova.billing.provider.dto.PaymentExecutionRequest;
import com.matrixova.billing.provider.dto.PaymentExecutionResult;
import com.matrixova.billing.provider.dto.RefundExecutionRequest;
import com.matrixova.billing.provider.dto.RefundExecutionResult;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Slf4j
@Component
public class ManualCardPaymentProvider implements PaymentProvider {

    public static final String PROVIDER_NAME = "MANUAL_CARD";

    @Override
    public String getProviderName() {
        return PROVIDER_NAME;
    }

    @Override
    public boolean supports(PaymentMethod paymentMethod) {
        return paymentMethod == PaymentMethod.CREDIT_CARD || paymentMethod == PaymentMethod.DEBIT_CARD;
    }

    @Override
    public PaymentExecutionResult processPayment(PaymentExecutionRequest request) {
        log.info("Processing MANUAL CARD / POS payment for invoice {} amount {} {}", request.getInvoiceId(), request.getAmount(), request.getCurrency());
        String transactionId = "POS-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        String rawResponse = "{\"status\":\"POS_CONFIRMED\",\"transactionId\":\"" + transactionId + "\"}";

        return PaymentExecutionResult.success(
            PROVIDER_NAME,
            transactionId,
            null,
            rawResponse
        );
    }

    @Override
    public RefundExecutionResult processRefund(RefundExecutionRequest request) {
        log.info("Processing MANUAL CARD refund for payment {} amount {} {}", request.getPaymentId(), request.getAmount(), request.getCurrency());
        String refundTransactionId = "POS-REF-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        String rawResponse = "{\"status\":\"POS_REFUNDED\",\"refundTransactionId\":\"" + refundTransactionId + "\"}";

        return RefundExecutionResult.success(
            PROVIDER_NAME,
            refundTransactionId,
            rawResponse
        );
    }
}
