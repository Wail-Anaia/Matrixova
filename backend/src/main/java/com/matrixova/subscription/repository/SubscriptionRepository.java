package com.matrixova.subscription.repository;

import com.matrixova.subscription.domain.Subscription;
import com.matrixova.subscription.domain.SubscriptionStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface SubscriptionRepository extends JpaRepository<Subscription, UUID>, JpaSpecificationExecutor<Subscription> {

    Optional<Subscription> findByOrganizationIdAndId(UUID organizationId, UUID id);

    List<Subscription> findByOrganizationIdAndCustomerId(UUID organizationId, UUID customerId);

    List<Subscription> findByOrganizationIdAndCustomerIdAndStatusIn(UUID organizationId, UUID customerId, List<SubscriptionStatus> statuses);

    List<Subscription> findByOrganizationIdAndPlanId(UUID organizationId, UUID planId);

    long countByOrganizationIdAndStatus(UUID organizationId, SubscriptionStatus status);

    List<Subscription> findByStatusAndEndDateLessThan(SubscriptionStatus status, LocalDate date);

    @org.springframework.data.jpa.repository.Query("SELECT s FROM Subscription s WHERE s.organizationId = :orgId AND s.autoRenew = true AND s.status IN ('ACTIVE', 'EXPIRING') AND s.nextBillingDate <= :date")
    List<Subscription> findDueForRecurringBilling(@org.springframework.data.repository.query.Param("orgId") UUID orgId, @org.springframework.data.repository.query.Param("date") LocalDate date);

    @org.springframework.data.jpa.repository.Query("SELECT s FROM Subscription s WHERE s.autoRenew = true AND s.status IN ('ACTIVE', 'EXPIRING') AND s.nextBillingDate <= :date")
    List<Subscription> findAllDueForRecurringBilling(@org.springframework.data.repository.query.Param("date") LocalDate date);
}
