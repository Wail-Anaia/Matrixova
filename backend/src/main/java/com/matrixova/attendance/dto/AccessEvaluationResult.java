package com.matrixova.attendance.dto;

import com.matrixova.attendance.domain.AttendanceRejectionReason;
import com.matrixova.customer.domain.Customer;
import com.matrixova.subscription.domain.Subscription;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AccessEvaluationResult {

    private boolean granted;
    private Customer customer;
    private Subscription subscription;
    private AttendanceRejectionReason rejectionReason;
    private String message;

    public static AccessEvaluationResult allowed(Customer customer, Subscription subscription) {
        return AccessEvaluationResult.builder()
            .granted(true)
            .customer(customer)
            .subscription(subscription)
            .build();
    }

    public static AccessEvaluationResult denied(Customer customer, Subscription subscription, AttendanceRejectionReason reason, String message) {
        return AccessEvaluationResult.builder()
            .granted(false)
            .customer(customer)
            .subscription(subscription)
            .rejectionReason(reason)
            .message(message)
            .build();
    }
}
