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
public class BankTransferPaymentProvider implements PaymentProvider {

    public static final String PROVIDER_NAME = "BANK_TRANSFER";

    @Override
    public String getProviderName() {
        return PROVIDER_NAME;
    }

    @Override
    public boolean supports(PaymentMethod paymentMethod) {
        return paymentMethod == PaymentMethod.BANK_TRANSFER;
    }

    @Override
    public PaymentExecutionResult processPayment(PaymentExecutionRequest request) {
        log.info("Processing BANK TRANSFER payment for invoice {} amount {} {}", request.getInvoiceId(), request.getAmount(), request.getCurrency());
        String transactionId = "WIRE-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        String rawResponse = "{\"status\":\"BANK_WIRE_CONFIRMED\",\"transactionId\":\"" + transactionId + "\"}";

        return PaymentExecutionResult.success(
            PROVIDER_NAME,
            transactionId,
            null,
            rawResponse
        );
    }

    @Override
    public RefundExecutionResult processRefund(RefundExecutionRequest request) {
        log.info("Processing BANK TRANSFER refund for payment {} amount {} {}", request.getPaymentId(), request.getAmount(), request.getCurrency());
        String refundTransactionId = "WIRE-REF-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        String rawResponse = "{\"status\":\"BANK_WIRE_REFUNDED\",\"refundTransactionId\":\"" + refundTransactionId + "\"}";

        return RefundExecutionResult.success(
            PROVIDER_NAME,
            refundTransactionId,
            rawResponse
        );
    }
}
