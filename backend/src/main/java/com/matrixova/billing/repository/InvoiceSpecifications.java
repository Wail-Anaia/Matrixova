package com.matrixova.billing.repository;

import com.matrixova.billing.domain.Invoice;
import com.matrixova.billing.dto.InvoiceSearchCriteria;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class InvoiceSpecifications {

    public static Specification<Invoice> withSearchCriteria(UUID organizationId, InvoiceSearchCriteria criteria) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            // 1. Mandatory Tenant Scoping (Strict server-side isolation)
            predicates.add(cb.equal(root.get("organizationId"), organizationId));

            if (criteria == null) {
                return cb.and(predicates.toArray(new Predicate[0]));
            }

            // 2. Customer filter
            if (criteria.getCustomerId() != null) {
                predicates.add(cb.equal(root.get("customerId"), criteria.getCustomerId()));
            }

            // 3. Subscription filter
            if (criteria.getSubscriptionId() != null) {
                predicates.add(cb.equal(root.get("subscriptionId"), criteria.getSubscriptionId()));
            }

            // 4. Status filter
            if (criteria.getStatus() != null) {
                predicates.add(cb.equal(root.get("status"), criteria.getStatus()));
            }

            // 5. Date range
            if (criteria.getFromDate() != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("issueDate"), criteria.getFromDate()));
            }
            if (criteria.getToDate() != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("issueDate"), criteria.getToDate()));
            }

            // 6. Free-text search query (Invoice Number, Notes)
            if (criteria.getQuery() != null && !criteria.getQuery().isBlank()) {
                String term = "%" + criteria.getQuery().trim().toLowerCase() + "%";
                Predicate searchPredicate = cb.or(
                    cb.like(cb.lower(root.get("invoiceNumber")), term),
                    cb.like(cb.lower(root.get("notes")), term)
                );
                predicates.add(searchPredicate);
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
