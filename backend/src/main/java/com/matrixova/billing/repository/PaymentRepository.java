package com.matrixova.billing.repository;

import com.matrixova.billing.domain.Payment;
import com.matrixova.billing.domain.PaymentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface PaymentRepository extends JpaRepository<Payment, UUID>, JpaSpecificationExecutor<Payment> {

    Optional<Payment> findByOrganizationIdAndId(UUID organizationId, UUID id);

    Optional<Payment> findByOrganizationIdAndPaymentNumber(UUID organizationId, String paymentNumber);

    List<Payment> findByOrganizationIdAndInvoiceId(UUID organizationId, UUID invoiceId);

    List<Payment> findByOrganizationIdAndCustomerId(UUID organizationId, UUID customerId);

    long countByOrganizationIdAndStatus(UUID organizationId, PaymentStatus status);
}
