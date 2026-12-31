package com.matrixova.attendance.service;

import com.matrixova.attendance.domain.AttendanceRejectionReason;
import com.matrixova.attendance.domain.AttendanceStatus;
import com.matrixova.attendance.dto.AccessEvaluationResult;
import com.matrixova.attendance.repository.AttendanceRepository;
import com.matrixova.customer.domain.Customer;
import com.matrixova.customer.domain.CustomerStatus;
import com.matrixova.organization.domain.Branch;
import com.matrixova.subscription.domain.Subscription;
import com.matrixova.subscription.domain.SubscriptionStatus;
import com.matrixova.subscription.repository.SubscriptionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class AccessRuleEvaluator {

    private final SubscriptionRepository subscriptionRepository;
    private final AttendanceRepository attendanceRepository;

    @Transactional(readOnly = true)
    public AccessEvaluationResult evaluate(UUID organizationId, Customer customer, Branch branch, LocalDate today) {
        if (customer == null) {
            return AccessEvaluationResult.denied(null, null, AttendanceRejectionReason.CUSTOMER_NOT_FOUND, "Customer record not found");
        }

        // 1. Customer lifecycle status checks
        if (customer.getStatus() == CustomerStatus.INACTIVE) {
            return AccessEvaluationResult.denied(customer, null, AttendanceRejectionReason.CUSTOMER_INACTIVE, "Customer account is inactive");
        }
        if (customer.getStatus() == CustomerStatus.SUSPENDED) {
            return AccessEvaluationResult.denied(customer, null, AttendanceRejectionReason.CUSTOMER_SUSPENDED, "Customer account is suspended");
        }
        if (customer.getStatus() == CustomerStatus.ARCHIVED) {
            return AccessEvaluationResult.denied(customer, null, AttendanceRejectionReason.CUSTOMER_ARCHIVED, "Customer account is archived");
        }

        // 2. Branch status checks
        if (branch == null) {
            return AccessEvaluationResult.denied(customer, null, AttendanceRejectionReason.BRANCH_NOT_FOUND, "Branch not found");
        }
        if (!branch.isActive()) {
            return AccessEvaluationResult.denied(customer, null, AttendanceRejectionReason.BRANCH_INACTIVE, "Branch is currently closed or inactive");
        }

        // 3. Subscription checks
        List<Subscription> subscriptions = subscriptionRepository.findByOrganizationIdAndCustomerId(organizationId, customer.getId());
        if (subscriptions.isEmpty()) {
            return AccessEvaluationResult.denied(customer, null, AttendanceRejectionReason.NO_ACTIVE_SUBSCRIPTION, "No subscription found for customer");
        }

        // Check for active or expiring subscriptions valid for today
        Subscription validSubscription = null;
        boolean hasPausedSub = false;
        boolean hasExpiredSub = false;
        boolean hasFutureSub = false;

        for (Subscription sub : subscriptions) {
            if (sub.getStatus() == SubscriptionStatus.PAUSED) {
                hasPausedSub = true;
                continue;
            }

            if (sub.getStatus() == SubscriptionStatus.ACTIVE || sub.getStatus() == SubscriptionStatus.EXPIRING) {
                if (sub.getStartDate() != null && sub.getStartDate().isAfter(today)) {
                    hasFutureSub = true;
                } else if (sub.getEndDate() != null && sub.getEndDate().isBefore(today)) {
                    hasExpiredSub = true;
                } else {
                    // Start <= today <= End -> Valid!
                    validSubscription = sub;
                    break;
                }
            } else if (sub.getStatus() == SubscriptionStatus.EXPIRED || sub.getStatus() == SubscriptionStatus.CANCELLED) {
                hasExpiredSub = true;
            }
        }

        if (validSubscription == null) {
            if (hasPausedSub) {
                return AccessEvaluationResult.denied(customer, null, AttendanceRejectionReason.SUBSCRIPTION_PAUSED, "Subscription is currently frozen / paused");
            }
            if (hasFutureSub) {
                return AccessEvaluationResult.denied(customer, null, AttendanceRejectionReason.SUBSCRIPTION_NOT_STARTED, "Subscription has not started yet");
            }
            if (hasExpiredSub) {
                return AccessEvaluationResult.denied(customer, null, AttendanceRejectionReason.SUBSCRIPTION_EXPIRED, "Subscription has expired");
            }
            return AccessEvaluationResult.denied(customer, null, AttendanceRejectionReason.NO_ACTIVE_SUBSCRIPTION, "No active valid subscription found for today");
        }

        // 4. Branch capacity checks
        if (branch.getCapacity() > 0) {
            long currentOccupancy = attendanceRepository.countByOrganizationIdAndBranchIdAndStatusAndCheckOutTimeIsNull(
                organizationId, branch.getId(), AttendanceStatus.APPROVED);
            if (currentOccupancy >= branch.getCapacity()) {
                return AccessEvaluationResult.denied(customer, validSubscription, AttendanceRejectionReason.CAPACITY_EXCEEDED, 
                    "Branch maximum capacity reached (" + branch.getCapacity() + " attendees)");
            }
        }

        return AccessEvaluationResult.allowed(customer, validSubscription);
    }
}
