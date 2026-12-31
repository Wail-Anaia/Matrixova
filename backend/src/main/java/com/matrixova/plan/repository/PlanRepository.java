package com.matrixova.plan.repository;

import com.matrixova.plan.domain.Plan;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface PlanRepository extends JpaRepository<Plan, UUID> {

    List<Plan> findByOrganizationId(UUID organizationId);

    List<Plan> findByOrganizationIdAndIsActiveTrue(UUID organizationId);

    Optional<Plan> findByOrganizationIdAndId(UUID organizationId, UUID id);

    Optional<Plan> findByOrganizationIdAndCode(UUID organizationId, String code);

    boolean existsByOrganizationIdAndCodeIgnoreCase(UUID organizationId, String code);
}
