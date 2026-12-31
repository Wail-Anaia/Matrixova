package com.matrixova.organization.repository;

import com.matrixova.organization.domain.Branch;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface BranchRepository extends JpaRepository<Branch, UUID> {
    List<Branch> findByOrganizationId(UUID organizationId);
    Optional<Branch> findByOrganizationIdAndCode(UUID organizationId, String code);
    Optional<Branch> findByIdAndOrganizationId(UUID id, UUID organizationId);
    Optional<Branch> findByOrganizationIdAndId(UUID organizationId, UUID id);
}
