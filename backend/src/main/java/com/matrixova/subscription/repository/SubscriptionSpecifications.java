package com.matrixova.subscription.repository;

import com.matrixova.subscription.domain.Subscription;
import com.matrixova.subscription.domain.SubscriptionStatus;
import com.matrixova.subscription.dto.SubscriptionSearchCriteria;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class SubscriptionSpecifications {

    public static Specification<Subscription> withSearchCriteria(UUID organizationId, SubscriptionSearchCriteria criteria) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            // 1. Strict Tenant Isolation
            predicates.add(cb.equal(root.get("organizationId"), organizationId));

            if (criteria != null) {
                // Customer Filter
                if (criteria.getCustomerId() != null) {
                    predicates.add(cb.equal(root.get("customerId"), criteria.getCustomerId()));
                }

                // Plan Filter
                if (criteria.getPlanId() != null) {
                    predicates.add(cb.equal(root.get("planId"), criteria.getPlanId()));
                }

                // Status Filter
                if (criteria.getStatus() != null) {
                    predicates.add(cb.equal(root.get("status"), criteria.getStatus()));
                }

                // Auto-Renew Filter
                if (criteria.getAutoRenew() != null) {
                    predicates.add(cb.equal(root.get("autoRenew"), criteria.getAutoRenew()));
                }

                // Number Search
                if (criteria.getQuery() != null && !criteria.getQuery().isBlank()) {
                    String term = "%" + criteria.getQuery().trim().toLowerCase() + "%";
                    predicates.add(cb.like(cb.lower(root.get("subscriptionNumber")), term));
                }
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
