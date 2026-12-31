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
public class StripePaymentProvider implements PaymentProvider {

    public static final String PROVIDER_NAME = "STRIPE";

    @Override
    public String getProviderName() {
        return PROVIDER_NAME;
    }

    @Override
    public boolean supports(PaymentMethod paymentMethod) {
        return paymentMethod == PaymentMethod.STRIPE;
    }

    @Override
    public PaymentExecutionResult processPayment(PaymentExecutionRequest request) {
        log.info("Processing STRIPE payment for invoice {} amount {} {}", request.getInvoiceId(), request.getAmount(), request.getCurrency());
        String transactionId = "pi_mock_" + UUID.randomUUID().toString().replace("-", "");
        String receiptUrl = "https://pay.stripe.com/receipts/mock/" + transactionId;
        String rawResponse = String.format(
            "{\"id\":\"%s\",\"object\":\"payment_intent\",\"amount\":%s,\"currency\":\"%s\",\"status\":\"succeeded\"}",
            transactionId,
            request.getAmount(),
            request.getCurrency().toLowerCase()
        );

        return PaymentExecutionResult.success(
            PROVIDER_NAME,
            transactionId,
            receiptUrl,
            rawResponse
        );
    }

    @Override
    public RefundExecutionResult processRefund(RefundExecutionRequest request) {
        log.info("Processing STRIPE refund for payment {} amount {} {}", request.getPaymentId(), request.getAmount(), request.getCurrency());
        String refundTransactionId = "re_mock_" + UUID.randomUUID().toString().replace("-", "");
        String rawResponse = String.format(
            "{\"id\":\"%s\",\"object\":\"refund\",\"amount\":%s,\"currency\":\"%s\",\"status\":\"succeeded\"}",
            refundTransactionId,
            request.getAmount(),
            request.getCurrency().toLowerCase()
        );

        return RefundExecutionResult.success(
            PROVIDER_NAME,
            refundTransactionId,
            rawResponse
        );
    }
}
