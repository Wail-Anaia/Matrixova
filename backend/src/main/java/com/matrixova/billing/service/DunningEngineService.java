package com.matrixova.billing.service;

import com.matrixova.billing.domain.*;
import com.matrixova.billing.dto.DunningCaseDto;
import com.matrixova.billing.dto.ProcessPaymentRequest;
import com.matrixova.billing.repository.DunningCaseRepository;
import com.matrixova.billing.repository.InvoiceRepository;
import com.matrixova.customer.domain.Customer;
import com.matrixova.customer.repository.CustomerRepository;
import com.matrixova.shared.dto.PageResponse;
import com.matrixova.shared.exception.ResourceNotFoundException;
import com.matrixova.shared.multitenancy.TenantContext;
import com.matrixova.shared.security.SecurityUtils;
import com.matrixova.subscription.domain.Subscription;
import com.matrixova.subscription.domain.SubscriptionStatus;
import com.matrixova.subscription.repository.SubscriptionRepository;
import com.matrixova.subscription.service.SubscriptionStateMachine;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class DunningEngineService {

    private final DunningCaseRepository dunningCaseRepository;
    private final InvoiceRepository invoiceRepository;
    private final SubscriptionRepository subscriptionRepository;
    private final CustomerRepository customerRepository;
    private final PaymentService paymentService;
    private final SubscriptionStateMachine stateMachine;

    @Transactional
    public int processDunningRetries(UUID organizationId, Instant now) {
        Instant executionTime = now != null ? now : Instant.now();
        LocalDate today = LocalDate.now();

        UUID previousTenant = TenantContext.getTenantId();
        TenantContext.setTenantId(organizationId);

        try {
            List<DunningStatus> activeStatuses = List.of(DunningStatus.OPEN, DunningStatus.IN_GRACE_PERIOD, DunningStatus.RETRYING);
            List<DunningCase> cases = dunningCaseRepository.findDueForRetryByOrg(organizationId, activeStatuses, executionTime);

            log.info("Processing {} active dunning cases for org {}", cases.size(), organizationId);
            int resolvedCount = 0;

            for (DunningCase dCase : cases) {
                Invoice invoice = invoiceRepository.findByOrganizationIdAndId(organizationId, dCase.getInvoiceId()).orElse(null);
                Subscription subscription = subscriptionRepository.findByOrganizationIdAndId(organizationId, dCase.getSubscriptionId()).orElse(null);

                if (invoice == null || subscription == null) {
                    log.warn("Invoice or subscription missing for dunning case {}. Marking CANCELLED.", dCase.getId());
                    dCase.setStatus(DunningStatus.CANCELLED);
                    dCase.setResolvedAt(executionTime);
                    dunningCaseRepository.save(dCase);
                    continue;
                }

                // 1. Check if invoice is already paid or voided
                if (invoice.getStatus() == InvoiceStatus.PAID || invoice.getStatus() == InvoiceStatus.VOID) {
                    dCase.setStatus(DunningStatus.RESOLVED);
                    dCase.setResolvedAt(executionTime);
                    dunningCaseRepository.save(dCase);

                    if (subscription.getStatus() == SubscriptionStatus.EXPIRING || subscription.getStatus() == SubscriptionStatus.PAUSED) {
                        stateMachine.transition(subscription, SubscriptionStatus.ACTIVE, "Dunning resolved; invoice " + invoice.getInvoiceNumber() + " settled.");
                        subscriptionRepository.save(subscription);
                    }
                    resolvedCount++;
                    continue;
                }

                // 2. Check if grace period is exceeded or max attempts exhausted
                boolean graceExpired = dCase.getGracePeriodEndDate() != null && today.isAfter(dCase.getGracePeriodEndDate());
                boolean attemptsExhausted = dCase.getAttemptCount() >= dCase.getMaxAttempts();

                if (graceExpired || attemptsExhausted) {
                    log.info("Dunning case {} exhausted for sub {} (graceExpired={}, attemptsExhausted={})",
                        dCase.getId(), subscription.getId(), graceExpired, attemptsExhausted);

                    dCase.setStatus(DunningStatus.EXHAUSTED);
                    dCase.setLastAttemptAt(executionTime);
                    dunningCaseRepository.save(dCase);

                    invoice.setStatus(InvoiceStatus.OVERDUE);
                    invoiceRepository.save(invoice);

                    if (subscription.getStatus() == SubscriptionStatus.ACTIVE || subscription.getStatus() == SubscriptionStatus.EXPIRING) {
                        stateMachine.transition(subscription, SubscriptionStatus.PAUSED, "Suspended due to dunning exhaustion / unpaid invoice " + invoice.getInvoiceNumber());
                        subscriptionRepository.save(subscription);
                    }
                    continue;
                }

                // 3. Attempt Payment Retry
                boolean retrySuccess = false;
                String attemptError = null;
                try {
                    String idempotencyKey = String.format("dun-retry-%s-att-%d", dCase.getId(), dCase.getAttemptCount() + 1);
                    ProcessPaymentRequest payReq = ProcessPaymentRequest.builder()
                        .invoiceId(invoice.getId())
                        .amount(invoice.getRemainingBalance())
                        .paymentMethod(PaymentMethod.STRIPE)
                        .idempotencyKey(idempotencyKey)
                        .notes("Dunning automatic retry attempt #" + (dCase.getAttemptCount() + 1))
                        .build();

                    paymentService.processPayment(payReq);
                    retrySuccess = true;
                } catch (Exception ex) {
                    attemptError = ex.getMessage();
                    log.warn("Dunning retry failed for case {}: {}", dCase.getId(), ex.getMessage());
                }

                dCase.setAttemptCount(dCase.getAttemptCount() + 1);
                dCase.setLastAttemptAt(executionTime);

                if (retrySuccess) {
                    dCase.setStatus(DunningStatus.RESOLVED);
                    dCase.setResolvedAt(executionTime);
                    dCase.setLastErrorMessage(null);
                    dunningCaseRepository.save(dCase);

                    if (subscription.getStatus() == SubscriptionStatus.EXPIRING || subscription.getStatus() == SubscriptionStatus.PAUSED) {
                        stateMachine.transition(subscription, SubscriptionStatus.ACTIVE, "Dunning retry succeeded; membership reactivated.");
                        subscriptionRepository.save(subscription);
                    }
                    resolvedCount++;
                } else {
                    dCase.setStatus(DunningStatus.RETRYING);
                    dCase.setLastErrorMessage(attemptError);
                    // Exponential backoff: 24h, 48h, 72h
                    Duration nextDelay = Duration.ofHours(24L * Math.min(3, dCase.getAttemptCount()));
                    dCase.setNextRetryAt(executionTime.plus(nextDelay));
                    dunningCaseRepository.save(dCase);
                }
            }

            return resolvedCount;
        } finally {
            TenantContext.setTenantId(previousTenant);
        }
    }

    @Transactional
    public DunningCaseDto retryDunningCase(UUID dCaseId) {
        UUID organizationId = SecurityUtils.getRequiredTenantId();
        DunningCase dCase = dunningCaseRepository.findByOrganizationIdAndId(organizationId, dCaseId)
            .orElseThrow(() -> new ResourceNotFoundException("DunningCase", dCaseId));

        Invoice invoice = invoiceRepository.findByOrganizationIdAndId(organizationId, dCase.getInvoiceId())
            .orElseThrow(() -> new ResourceNotFoundException("Invoice", dCase.getInvoiceId()));

        Subscription subscription = subscriptionRepository.findByOrganizationIdAndId(organizationId, dCase.getSubscriptionId())
            .orElseThrow(() -> new ResourceNotFoundException("Subscription", dCase.getSubscriptionId()));

        if (invoice.getStatus() == InvoiceStatus.PAID) {
            dCase.setStatus(DunningStatus.RESOLVED);
            dCase.setResolvedAt(Instant.now());
            dunningCaseRepository.save(dCase);
            return mapToDto(dCase, subscription, invoice, null);
        }

        Instant now = Instant.now();
        dCase.setAttemptCount(dCase.getAttemptCount() + 1);
        dCase.setLastAttemptAt(now);

        try {
            String idempotencyKey = String.format("dun-man-retry-%s-%d", dCase.getId(), System.currentTimeMillis());
            ProcessPaymentRequest payReq = ProcessPaymentRequest.builder()
                .invoiceId(invoice.getId())
                .amount(invoice.getRemainingBalance())
                .paymentMethod(PaymentMethod.STRIPE)
                .idempotencyKey(idempotencyKey)
                .notes("Manual dunning retry by staff")
                .build();

            paymentService.processPayment(payReq);
            dCase.setStatus(DunningStatus.RESOLVED);
            dCase.setResolvedAt(now);
            dCase.setLastErrorMessage(null);

            if (subscription.getStatus() == SubscriptionStatus.EXPIRING || subscription.getStatus() == SubscriptionStatus.PAUSED) {
                stateMachine.transition(subscription, SubscriptionStatus.ACTIVE, "Manual dunning retry succeeded; membership reactivated.");
                subscriptionRepository.save(subscription);
            }
        } catch (Exception ex) {
            dCase.setStatus(DunningStatus.RETRYING);
            dCase.setLastErrorMessage(ex.getMessage());
            dCase.setNextRetryAt(now.plus(Duration.ofHours(24)));
        }

        DunningCase saved = dunningCaseRepository.save(dCase);
        Customer customer = customerRepository.findByOrganizationIdAndId(organizationId, dCase.getCustomerId()).orElse(null);
        return mapToDto(saved, subscription, invoice, customer);
    }

    @Transactional(readOnly = true)
    public PageResponse<DunningCaseDto> getDunningCases(DunningStatus status, Pageable pageable) {
        UUID organizationId = SecurityUtils.getRequiredTenantId();
        Page<DunningCase> page = status != null
            ? dunningCaseRepository.findByOrganizationIdAndStatusOrderByCreatedAtDesc(organizationId, status, pageable)
            : dunningCaseRepository.findByOrganizationIdOrderByCreatedAtDesc(organizationId, pageable);

        return PageResponse.from(page.map(d -> {
            Subscription sub = subscriptionRepository.findByOrganizationIdAndId(organizationId, d.getSubscriptionId()).orElse(null);
            Invoice inv = invoiceRepository.findByOrganizationIdAndId(organizationId, d.getInvoiceId()).orElse(null);
            Customer cust = customerRepository.findByOrganizationIdAndId(organizationId, d.getCustomerId()).orElse(null);
            return mapToDto(d, sub, inv, cust);
        }));
    }

    public DunningCaseDto mapToDto(DunningCase d, Subscription sub, Invoice inv, Customer cust) {
        String custName = cust != null ? cust.getFirstName() + " " + cust.getLastName() : "Customer " + d.getCustomerId();
        String invNum = inv != null ? inv.getInvoiceNumber() : "";
        String subNum = sub != null ? sub.getSubscriptionNumber() : "";

        return DunningCaseDto.builder()
            .id(d.getId())
            .organizationId(d.getOrganizationId())
            .subscriptionId(d.getSubscriptionId())
            .invoiceId(d.getInvoiceId())
            .customerId(d.getCustomerId())
            .customerName(custName)
            .invoiceNumber(invNum)
            .subscriptionNumber(subNum)
            .status(d.getStatus())
            .attemptCount(d.getAttemptCount())
            .maxAttempts(d.getMaxAttempts())
            .nextRetryAt(d.getNextRetryAt())
            .lastAttemptAt(d.getLastAttemptAt())
            .lastErrorMessage(d.getLastErrorMessage())
            .gracePeriodEndDate(d.getGracePeriodEndDate())
            .resolvedAt(d.getResolvedAt())
            .createdAt(d.getCreatedAt())
            .updatedAt(d.getUpdatedAt())
            .build();
    }
}

