package com.matrixova.subscription.service;

import com.matrixova.customer.domain.Customer;
import com.matrixova.customer.repository.CustomerRepository;
import com.matrixova.plan.domain.BillingCycle;
import com.matrixova.plan.domain.Plan;
import com.matrixova.plan.repository.PlanRepository;
import com.matrixova.shared.dto.PageResponse;
import com.matrixova.shared.exception.BusinessException;
import com.matrixova.shared.exception.ResourceNotFoundException;
import com.matrixova.shared.security.SecurityUtils;
import com.matrixova.shared.sequence.service.SequenceGeneratorService;
import com.matrixova.subscription.domain.Subscription;
import com.matrixova.subscription.domain.SubscriptionStatus;
import com.matrixova.subscription.dto.*;
import com.matrixova.subscription.repository.SubscriptionFreezeRepository;
import com.matrixova.subscription.repository.SubscriptionHistoryRepository;
import com.matrixova.subscription.repository.SubscriptionRepository;
import com.matrixova.subscription.repository.SubscriptionSpecifications;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class SubscriptionService {

    private final SubscriptionRepository subscriptionRepository;
    private final SubscriptionFreezeRepository freezeRepository;
    private final SubscriptionHistoryRepository historyRepository;
    private final PlanRepository planRepository;
    private final CustomerRepository customerRepository;
    private final SequenceGeneratorService sequenceGeneratorService;
    private final SubscriptionStateMachine stateMachine;
    private final SubscriptionFreezeService freezeService;

    @Transactional
    public SubscriptionDto createSubscription(CreateSubscriptionRequest request) {
        UUID organizationId = SecurityUtils.getRequiredTenantId();

        Customer customer = customerRepository.findByOrganizationIdAndId(organizationId, request.getCustomerId())
            .orElseThrow(() -> new ResourceNotFoundException("Customer", request.getCustomerId()));

        Plan plan = planRepository.findByOrganizationIdAndId(organizationId, request.getPlanId())
            .orElseThrow(() -> new ResourceNotFoundException("Plan", request.getPlanId()));

        if (!plan.isActive()) {
            throw new BusinessException(
                "Cannot subscribe to an inactive plan: " + plan.getName(),
                "INACTIVE_PLAN",
                HttpStatus.BAD_REQUEST
            );
        }

        LocalDate startDate = request.getStartDate() != null ? request.getStartDate() : LocalDate.now();
        LocalDate endDate = calculateEndDate(startDate, plan);
        LocalDate nextBillingDate = endDate.plusDays(1);
        LocalDate gracePeriodEndDate = endDate.plusDays(plan.getGracePeriodDays());

        boolean immediate = request.getImmediateActivation() == null || request.getImmediateActivation();
        SubscriptionStatus targetStatus = immediate ? SubscriptionStatus.ACTIVE : SubscriptionStatus.PENDING;
        boolean autoRenew = request.getAutoRenew() != null ? request.getAutoRenew() : false;

        String subscriptionNumber = sequenceGeneratorService.generateNextNumber(organizationId, "SUBSCRIPTION", "SUB-");

        Subscription subscription = Subscription.builder()
            .customerId(customer.getId())
            .planId(plan.getId())
            .subscriptionNumber(subscriptionNumber)
            .status(SubscriptionStatus.PENDING)
            .startDate(startDate)
            .endDate(endDate)
            .nextBillingDate(nextBillingDate)
            .autoRenew(autoRenew)
            .gracePeriodEndDate(gracePeriodEndDate)
            .price(plan.getPrice())
            .currency(plan.getCurrency())
            .billingCycle(plan.getBillingCycle())
            .intervalCount(plan.getIntervalCount())
            .durationDays(plan.getDurationDays())
            .maxFreezesAllowed(plan.getMaxFreezesAllowed())
            .maxFreezeDaysTotal(plan.getMaxFreezeDaysTotal())
            .gracePeriodDays(plan.getGracePeriodDays())
            .freezeCountUsed(0)
            .freezeDaysUsed(0)
            .build();

        subscription.setOrganizationId(organizationId);

        Subscription saved = subscriptionRepository.save(subscription);

        // Record creation / activation transition
        if (targetStatus == SubscriptionStatus.ACTIVE) {
            stateMachine.transition(saved, SubscriptionStatus.ACTIVE, "Subscription created and activated with plan: " + plan.getName());
        } else {
            stateMachine.transition(saved, SubscriptionStatus.PENDING, "Subscription created in pending state with plan: " + plan.getName());
        }

        log.info("Created subscription '{}' ({}) for customer {} in org {}",
            saved.getSubscriptionNumber(), saved.getId(), customer.getId(), organizationId);

        return getSubscriptionById(saved.getId());
    }

    @Transactional(readOnly = true)
    public SubscriptionDto getSubscriptionById(UUID id) {
        UUID organizationId = SecurityUtils.getRequiredTenantId();
        Subscription subscription = subscriptionRepository.findByOrganizationIdAndId(organizationId, id)
            .orElseThrow(() -> new ResourceNotFoundException("Subscription", id));

        Customer customer = customerRepository.findByOrganizationIdAndId(organizationId, subscription.getCustomerId())
            .orElse(null);

        Plan plan = planRepository.findByOrganizationIdAndId(organizationId, subscription.getPlanId())
            .orElse(null);

        return mapToDetailedDto(subscription, customer, plan);
    }

    @Transactional(readOnly = true)
    public PageResponse<SubscriptionSummaryDto> searchSubscriptions(SubscriptionSearchCriteria criteria, Pageable pageable) {
        UUID organizationId = SecurityUtils.getRequiredTenantId();
        Specification<Subscription> spec = SubscriptionSpecifications.withSearchCriteria(organizationId, criteria);
        Page<Subscription> page = subscriptionRepository.findAll(spec, pageable);

        // Batch load customer and plan names for summary
        List<UUID> customerIds = page.getContent().stream().map(Subscription::getCustomerId).distinct().toList();
        List<UUID> planIds = page.getContent().stream().map(Subscription::getPlanId).distinct().toList();

        Map<UUID, Customer> customerMap = customerRepository.findAllById(customerIds).stream()
            .collect(Collectors.toMap(Customer::getId, c -> c));

        Map<UUID, Plan> planMap = planRepository.findAllById(planIds).stream()
            .collect(Collectors.toMap(Plan::getId, p -> p));

        List<SubscriptionSummaryDto> items = page.getContent().stream()
            .map(sub -> {
                Customer c = customerMap.get(sub.getCustomerId());
                Plan p = planMap.get(sub.getPlanId());
                String custName = c != null ? c.getFirstName() + " " + c.getLastName() : "Unknown Customer";
                String custNum = c != null ? c.getCustomerNumber() : "";
                String planName = p != null ? p.getName() : "Unknown Plan";

                return SubscriptionSummaryDto.builder()
                    .id(sub.getId())
                    .organizationId(sub.getOrganizationId())
                    .customerId(sub.getCustomerId())
                    .customerName(custName)
                    .customerNumber(custNum)
                    .planId(sub.getPlanId())
                    .planName(planName)
                    .subscriptionNumber(sub.getSubscriptionNumber())
                    .status(sub.getStatus())
                    .startDate(sub.getStartDate())
                    .endDate(sub.getEndDate())
                    .nextBillingDate(sub.getNextBillingDate())
                    .autoRenew(sub.isAutoRenew())
                    .price(sub.getPrice())
                    .currency(sub.getCurrency())
                    .billingCycle(sub.getBillingCycle())
                    .freezeCountUsed(sub.getFreezeCountUsed())
                    .freezeDaysUsed(sub.getFreezeDaysUsed())
                    .build();
            })
            .collect(Collectors.toList());

        return PageResponse.<SubscriptionSummaryDto>builder()
            .items(items)
            .page(page.getNumber())
            .size(page.getSize())
            .totalElements(page.getTotalElements())
            .totalPages(page.getTotalPages())
            .hasNext(page.hasNext())
            .hasPrevious(page.hasPrevious())
            .build();
    }

    @Transactional
    public SubscriptionDto pauseSubscription(UUID id, PauseSubscriptionRequest request) {
        UUID organizationId = SecurityUtils.getRequiredTenantId();
        Subscription subscription = subscriptionRepository.findByOrganizationIdAndId(organizationId, id)
            .orElseThrow(() -> new ResourceNotFoundException("Subscription", id));

        Subscription paused = freezeService.pauseSubscription(subscription, request);
        return getSubscriptionById(paused.getId());
    }

    @Transactional
    public SubscriptionDto resumeSubscription(UUID id, String reason) {
        UUID organizationId = SecurityUtils.getRequiredTenantId();
        Subscription subscription = subscriptionRepository.findByOrganizationIdAndId(organizationId, id)
            .orElseThrow(() -> new ResourceNotFoundException("Subscription", id));

        Subscription resumed = freezeService.resumeSubscription(subscription, reason);
        return getSubscriptionById(resumed.getId());
    }

    @Transactional
    public SubscriptionDto cancelSubscription(UUID id, CancelSubscriptionRequest request) {
        UUID organizationId = SecurityUtils.getRequiredTenantId();
        Subscription subscription = subscriptionRepository.findByOrganizationIdAndId(organizationId, id)
            .orElseThrow(() -> new ResourceNotFoundException("Subscription", id));

        boolean immediate = request.getImmediate() == null || request.getImmediate();
        String reason = request.getCancellationReason() != null ? request.getCancellationReason() : "Customer requested cancellation";

        if (immediate) {
            subscription.setCancelledAt(Instant.now());
            subscription.setCancellationReason(reason);
            subscription.setAutoRenew(false);
            stateMachine.transition(subscription, SubscriptionStatus.CANCELLED, reason);
        } else {
            // End of period cancellation: turn off auto renewal
            subscription.setAutoRenew(false);
            subscription.setCancellationReason("Scheduled cancellation at period end: " + reason);
            log.info("Subscription {} marked to cancel at end of period ({})", subscription.getId(), subscription.getEndDate());
        }

        Subscription saved = subscriptionRepository.save(subscription);
        return getSubscriptionById(saved.getId());
    }

    @Transactional
    public void evaluateExpiration(LocalDate referenceDate) {
        LocalDate today = referenceDate != null ? referenceDate : LocalDate.now();

        // 1. Move active subscriptions past endDate but within grace period to EXPIRING
        List<Subscription> activeExpiring = subscriptionRepository.findByStatusAndEndDateLessThan(SubscriptionStatus.ACTIVE, today);
        for (Subscription sub : activeExpiring) {
            if (sub.getGracePeriodEndDate() != null && !today.isAfter(sub.getGracePeriodEndDate())) {
                stateMachine.transition(sub, SubscriptionStatus.EXPIRING, "Subscription past end date, in grace period until " + sub.getGracePeriodEndDate());
                subscriptionRepository.save(sub);
            } else {
                stateMachine.transition(sub, SubscriptionStatus.EXPIRED, "Subscription past validity period and grace period.");
                subscriptionRepository.save(sub);
            }
        }

        // 2. Move expiring subscriptions past gracePeriodEndDate to EXPIRED
        List<Subscription> expiringExpired = subscriptionRepository.findByStatusAndEndDateLessThan(SubscriptionStatus.EXPIRING, today);
        for (Subscription sub : expiringExpired) {
            if (sub.getGracePeriodEndDate() != null && today.isAfter(sub.getGracePeriodEndDate())) {
                stateMachine.transition(sub, SubscriptionStatus.EXPIRED, "Grace period ended on " + sub.getGracePeriodEndDate());
                subscriptionRepository.save(sub);
            }
        }
    }

    public LocalDate calculateEndDate(LocalDate startDate, Plan plan) {
        if (plan.getBillingCycle() == BillingCycle.MONTHLY) {
            return startDate.plusMonths(plan.getIntervalCount()).minusDays(1);
        } else if (plan.getBillingCycle() == BillingCycle.WEEKLY) {
            return startDate.plusWeeks(plan.getIntervalCount()).minusDays(1);
        } else if (plan.getBillingCycle() == BillingCycle.ANNUAL) {
            return startDate.plusYears(plan.getIntervalCount()).minusDays(1);
        } else {
            return startDate.plusDays(Math.max(1, plan.getDurationDays()) - 1);
        }
    }

    private SubscriptionDto mapToDetailedDto(Subscription sub, Customer customer, Plan plan) {
        String custName = customer != null ? customer.getFirstName() + " " + customer.getLastName() : "Unknown Customer";
        String custNum = customer != null ? customer.getCustomerNumber() : "";
        String planName = plan != null ? plan.getName() : "Unknown Plan";

        List<SubscriptionFreezeDto> freezeDtos = freezeRepository.findBySubscriptionIdOrderByFreezeStartDateDesc(sub.getId()).stream()
            .map(f -> SubscriptionFreezeDto.builder()
                .id(f.getId())
                .subscriptionId(f.getSubscription().getId())
                .freezeStartDate(f.getFreezeStartDate())
                .freezeEndDate(f.getFreezeEndDate())
                .actualResumeDate(f.getActualResumeDate())
                .reason(f.getReason())
                .approvedBy(f.getApprovedBy())
                .createdAt(f.getCreatedAt())
                .build())
            .collect(Collectors.toList());

        List<SubscriptionHistoryDto> historyDtos = historyRepository.findBySubscriptionIdOrderByCreatedAtDesc(sub.getId()).stream()
            .map(h -> SubscriptionHistoryDto.builder()
                .id(h.getId())
                .subscriptionId(h.getSubscription().getId())
                .fromStatus(h.getFromStatus())
                .toStatus(h.getToStatus())
                .reason(h.getReason())
                .changedBy(h.getChangedBy())
                .createdAt(h.getCreatedAt())
                .build())
            .collect(Collectors.toList());

        return SubscriptionDto.builder()
            .id(sub.getId())
            .organizationId(sub.getOrganizationId())
            .customerId(sub.getCustomerId())
            .customerName(custName)
            .customerNumber(custNum)
            .planId(sub.getPlanId())
            .planName(planName)
            .subscriptionNumber(sub.getSubscriptionNumber())
            .status(sub.getStatus())
            .startDate(sub.getStartDate())
            .endDate(sub.getEndDate())
            .nextBillingDate(sub.getNextBillingDate())
            .autoRenew(sub.isAutoRenew())
            .gracePeriodEndDate(sub.getGracePeriodEndDate())
            .pausedAt(sub.getPausedAt())
            .pauseResumeDate(sub.getPauseResumeDate())
            .cancelledAt(sub.getCancelledAt())
            .cancellationReason(sub.getCancellationReason())
            .freezeCountUsed(sub.getFreezeCountUsed())
            .freezeDaysUsed(sub.getFreezeDaysUsed())
            .price(sub.getPrice())
            .currency(sub.getCurrency())
            .billingCycle(sub.getBillingCycle())
            .intervalCount(sub.getIntervalCount())
            .durationDays(sub.getDurationDays())
            .maxFreezesAllowed(sub.getMaxFreezesAllowed())
            .maxFreezeDaysTotal(sub.getMaxFreezeDaysTotal())
            .gracePeriodDays(sub.getGracePeriodDays())
            .version(sub.getVersion())
            .createdAt(sub.getCreatedAt())
            .updatedAt(sub.getUpdatedAt())
            .freezes(freezeDtos)
            .history(historyDtos)
            .build();
    }
}
