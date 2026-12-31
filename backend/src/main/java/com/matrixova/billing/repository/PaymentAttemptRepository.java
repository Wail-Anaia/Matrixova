package com.matrixova.billing.repository;

import com.matrixova.billing.domain.PaymentAttempt;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface PaymentAttemptRepository extends JpaRepository<PaymentAttempt, UUID> {

    Optional<PaymentAttempt> findByIdempotencyKey(String idempotencyKey);

    boolean existsByIdempotencyKey(String idempotencyKey);

    List<PaymentAttempt> findByPaymentIdOrderByAttemptedAtDesc(UUID paymentId);

    List<PaymentAttempt> findByInvoiceIdOrderByAttemptedAtDesc(UUID invoiceId);
}
