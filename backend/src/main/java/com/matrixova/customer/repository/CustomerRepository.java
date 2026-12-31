package com.matrixova.customer.repository;

import com.matrixova.customer.domain.Customer;
import com.matrixova.customer.domain.CustomerStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface CustomerRepository extends JpaRepository<Customer, UUID>, JpaSpecificationExecutor<Customer> {

    Optional<Customer> findByOrganizationIdAndId(UUID organizationId, UUID id);

    Optional<Customer> findByOrganizationIdAndCustomerNumber(UUID organizationId, String customerNumber);

    Optional<Customer> findByOrganizationIdAndEmailIgnoreCase(UUID organizationId, String email);

    Optional<Customer> findByQrToken(String qrToken);

    boolean existsByOrganizationIdAndEmailIgnoreCase(UUID organizationId, String email);

    boolean existsByOrganizationIdAndCustomerNumber(UUID organizationId, String customerNumber);

    long countByOrganizationIdAndStatus(UUID organizationId, CustomerStatus status);
}
