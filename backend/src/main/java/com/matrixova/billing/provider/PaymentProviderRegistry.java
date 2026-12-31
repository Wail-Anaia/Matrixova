package com.matrixova.billing.provider;

import com.matrixova.billing.domain.PaymentMethod;
import com.matrixova.shared.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class PaymentProviderRegistry {

    private final List<PaymentProvider> providers;

    public PaymentProvider getProvider(PaymentMethod paymentMethod) {
        return providers.stream()
            .filter(p -> p.supports(paymentMethod))
            .findFirst()
            .orElseThrow(() -> new BusinessException(
                "No payment provider registered for payment method: " + paymentMethod,
                "UNSUPPORTED_PAYMENT_METHOD",
                HttpStatus.BAD_REQUEST
            ));
    }

    public PaymentProvider getProviderByName(String providerName) {
        return providers.stream()
            .filter(p -> p.getProviderName().equalsIgnoreCase(providerName))
            .findFirst()
            .orElseThrow(() -> new BusinessException(
                "No payment provider found with name: " + providerName,
                "PAYMENT_PROVIDER_NOT_FOUND",
                HttpStatus.NOT_FOUND
            ));
    }
}
