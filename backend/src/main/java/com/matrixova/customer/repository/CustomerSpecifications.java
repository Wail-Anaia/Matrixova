package com.matrixova.customer.repository;

import com.matrixova.customer.domain.Customer;
import com.matrixova.customer.domain.CustomerStatus;
import com.matrixova.customer.dto.CustomerSearchCriteria;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class CustomerSpecifications {

    public static Specification<Customer> withSearchCriteria(UUID organizationId, CustomerSearchCriteria criteria) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            // 1. Mandatory Tenant Scoping (Strict server-side isolation)
            predicates.add(cb.equal(root.get("organizationId"), organizationId));

            if (criteria == null) {
                // Default: Exclude archived unless requested
                predicates.add(cb.notEqual(root.get("status"), CustomerStatus.ARCHIVED));
                return cb.and(predicates.toArray(new Predicate[0]));
            }

            // 2. Status filter
            if (criteria.getStatus() != null) {
                predicates.add(cb.equal(root.get("status"), criteria.getStatus()));
            } else if (!Boolean.TRUE.equals(criteria.getIncludeArchived())) {
                predicates.add(cb.notEqual(root.get("status"), CustomerStatus.ARCHIVED));
            }

            // 3. Branch filter
            if (criteria.getBranchId() != null) {
                predicates.add(cb.equal(root.get("branchId"), criteria.getBranchId()));
            }

            // 4. Free-text search query (Name, Email, Phone, Customer Number)
            if (criteria.getQuery() != null && !criteria.getQuery().isBlank()) {
                String term = "%" + criteria.getQuery().trim().toLowerCase() + "%";
                Predicate searchPredicate = cb.or(
                    cb.like(cb.lower(root.get("firstName")), term),
                    cb.like(cb.lower(root.get("lastName")), term),
                    cb.like(cb.lower(root.get("email")), term),
                    cb.like(cb.lower(root.get("phone")), term),
                    cb.like(cb.lower(root.get("customerNumber")), term)
                );
                predicates.add(searchPredicate);
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
