package com.matrixova.billing.repository;

import com.matrixova.billing.domain.Payment;
import com.matrixova.billing.dto.PaymentSearchCriteria;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class PaymentSpecifications {

    public static Specification<Payment> withSearchCriteria(UUID organizationId, PaymentSearchCriteria criteria) {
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

            // 3. Invoice filter
            if (criteria.getInvoiceId() != null) {
                predicates.add(cb.equal(root.get("invoice").get("id"), criteria.getInvoiceId()));
            }

            // 4. Status filter
            if (criteria.getStatus() != null) {
                predicates.add(cb.equal(root.get("status"), criteria.getStatus()));
            }

            // 5. Payment method filter
            if (criteria.getPaymentMethod() != null) {
                predicates.add(cb.equal(root.get("paymentMethod"), criteria.getPaymentMethod()));
            }

            // 6. Date range (paidAt)
            if (criteria.getFromDate() != null) {
                Instant fromInstant = criteria.getFromDate().atStartOfDay().toInstant(ZoneOffset.UTC);
                predicates.add(cb.greaterThanOrEqualTo(root.get("paidAt"), fromInstant));
            }
            if (criteria.getToDate() != null) {
                Instant toInstant = criteria.getToDate().atTime(LocalTime.MAX).toInstant(ZoneOffset.UTC);
                predicates.add(cb.lessThanOrEqualTo(root.get("paidAt"), toInstant));
            }

            // 7. Free-text search query (Payment Number, Notes)
            if (criteria.getQuery() != null && !criteria.getQuery().isBlank()) {
                String term = "%" + criteria.getQuery().trim().toLowerCase() + "%";
                Predicate searchPredicate = cb.or(
                    cb.like(cb.lower(root.get("paymentNumber")), term),
                    cb.like(cb.lower(root.get("notes")), term)
                );
                predicates.add(searchPredicate);
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
