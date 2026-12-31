package com.matrixova.membership.repository;

import com.matrixova.membership.domain.OrganizationMembership;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface OrganizationMembershipRepository extends JpaRepository<OrganizationMembership, UUID> {

    @EntityGraph(attributePaths = {"organization", "roles", "roles.permissions"})
    List<OrganizationMembership> findByUserId(UUID userId);

    @EntityGraph(attributePaths = {"organization", "roles", "roles.permissions", "user"})
    Optional<OrganizationMembership> findByUserIdAndOrganizationId(UUID userId, UUID organizationId);

    boolean existsByUserIdAndOrganizationId(UUID userId, UUID organizationId);
}
