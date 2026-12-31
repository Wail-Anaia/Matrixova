package com.matrixova.billing.repository;

import com.matrixova.billing.domain.DunningCase;
import com.matrixova.billing.domain.DunningStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface DunningCaseRepository extends JpaRepository<DunningCase, UUID> {

    Optional<DunningCase> findByOrganizationIdAndId(UUID organizationId, UUID id);

    Optional<DunningCase> findByInvoiceId(UUID invoiceId);

    Optional<DunningCase> findByOrganizationIdAndInvoiceId(UUID organizationId, UUID invoiceId);

    List<DunningCase> findByOrganizationIdAndSubscriptionId(UUID organizationId, UUID subscriptionId);

    Page<DunningCase> findByOrganizationIdOrderByCreatedAtDesc(UUID organizationId, Pageable pageable);

    Page<DunningCase> findByOrganizationIdAndStatusOrderByCreatedAtDesc(UUID organizationId, DunningStatus status, Pageable pageable);

    @Query("SELECT d FROM DunningCase d WHERE d.status IN (:statuses) AND (d.nextRetryAt IS NULL OR d.nextRetryAt <= :now)")
    List<DunningCase> findDueForRetry(@Param("statuses") List<DunningStatus> statuses, @Param("now") Instant now);

    @Query("SELECT d FROM DunningCase d WHERE d.organizationId = :orgId AND d.status IN (:statuses) AND (d.nextRetryAt IS NULL OR d.nextRetryAt <= :now)")
    List<DunningCase> findDueForRetryByOrg(@Param("orgId") UUID orgId, @Param("statuses") List<DunningStatus> statuses, @Param("now") Instant now);

    long countByOrganizationIdAndStatus(UUID organizationId, DunningStatus status);
}

