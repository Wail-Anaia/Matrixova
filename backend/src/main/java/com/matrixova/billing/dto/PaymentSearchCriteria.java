package com.matrixova.billing.dto;

import com.matrixova.billing.domain.PaymentMethod;
import com.matrixova.billing.domain.PaymentStatus;
import lombok.*;

import java.time.LocalDate;
import java.util.UUID;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PaymentSearchCriteria {
    private UUID customerId;
    private UUID invoiceId;
    private PaymentStatus status;
    private PaymentMethod paymentMethod;
    private String query;
    private LocalDate fromDate;
    private LocalDate toDate;
}
