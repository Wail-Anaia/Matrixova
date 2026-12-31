package com.matrixova.billing.repository;

import com.matrixova.billing.domain.Invoice;
import com.matrixova.billing.domain.InvoiceStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface InvoiceRepository extends JpaRepository<Invoice, UUID>, JpaSpecificationExecutor<Invoice> {

    Optional<Invoice> findByOrganizationIdAndId(UUID organizationId, UUID id);

    Optional<Invoice> findByOrganizationIdAndInvoiceNumber(UUID organizationId, String invoiceNumber);

    List<Invoice> findByOrganizationIdAndCustomerId(UUID organizationId, UUID customerId);

    List<Invoice> findByOrganizationIdAndSubscriptionId(UUID organizationId, UUID subscriptionId);

    long countByOrganizationIdAndStatus(UUID organizationId, InvoiceStatus status);

    @Query("SELECT i FROM Invoice i WHERE i.status IN (:statuses) AND i.dueDate < :date")
    List<Invoice> findOverdueInvoices(@Param("statuses") List<InvoiceStatus> statuses, @Param("date") LocalDate date);
}
