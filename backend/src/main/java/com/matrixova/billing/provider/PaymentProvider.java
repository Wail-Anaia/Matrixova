package com.matrixova.billing.provider;

import com.matrixova.billing.domain.PaymentMethod;
import com.matrixova.billing.provider.dto.PaymentExecutionRequest;
import com.matrixova.billing.provider.dto.PaymentExecutionResult;
import com.matrixova.billing.provider.dto.RefundExecutionRequest;
import com.matrixova.billing.provider.dto.RefundExecutionResult;

public interface PaymentProvider {

    String getProviderName();

    boolean supports(PaymentMethod paymentMethod);

    PaymentExecutionResult processPayment(PaymentExecutionRequest request);

    RefundExecutionResult processRefund(RefundExecutionRequest request);
}
