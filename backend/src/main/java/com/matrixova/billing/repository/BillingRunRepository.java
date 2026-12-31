package com.matrixova.billing.repository;

import com.matrixova.billing.domain.BillingRun;
import com.matrixova.billing.domain.BillingRunStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface BillingRunRepository extends JpaRepository<BillingRun, UUID> {

    Optional<BillingRun> findByOrganizationIdAndId(UUID organizationId, UUID id);

    Page<BillingRun> findByOrganizationIdOrderByStartedAtDesc(UUID organizationId, Pageable pageable);

    List<BillingRun> findByOrganizationIdAndTargetDate(UUID organizationId, LocalDate targetDate);

    boolean existsByOrganizationIdAndTargetDateAndStatus(UUID organizationId, LocalDate targetDate, BillingRunStatus status);
}

