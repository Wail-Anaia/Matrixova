package com.matrixova.rbac.repository;

import com.matrixova.rbac.domain.Role;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface RoleRepository extends JpaRepository<Role, UUID> {
    List<Role> findByOrganizationId(UUID organizationId);
    Optional<Role> findByOrganizationIdAndCode(UUID organizationId, String code);
    Optional<Role> findByOrganizationIdIsNullAndCode(String code);
}
