package com.matrixova.billing.service;

import com.matrixova.billing.domain.*;
import com.matrixova.billing.dto.BillingRunDto;
import com.matrixova.billing.dto.CreateInvoiceItemRequest;
import com.matrixova.billing.dto.CreateInvoiceRequest;
import com.matrixova.billing.dto.InvoiceDto;
import com.matrixova.billing.dto.ProcessPaymentRequest;
import com.matrixova.billing.repository.BillingRunRepository;
import com.matrixova.billing.repository.DunningCaseRepository;
import com.matrixova.billing.repository.InvoiceRepository;
import com.matrixova.plan.domain.BillingCycle;
import com.matrixova.plan.domain.Plan;
import com.matrixova.plan.repository.PlanRepository;
import com.matrixova.shared.multitenancy.TenantContext;
import com.matrixova.shared.security.SecurityUtils;
import com.matrixova.subscription.domain.Subscription;
import com.matrixova.subscription.domain.SubscriptionStatus;
import com.matrixova.subscription.repository.SubscriptionRepository;
import com.matrixova.subscription.service.SubscriptionStateMachine;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class RecurringBillingService {

    private final BillingRunRepository billingRunRepository;
    private final DunningCaseRepository dunningCaseRepository;
    private final SubscriptionRepository subscriptionRepository;
    private final PlanRepository planRepository;
    private final InvoiceRepository invoiceRepository;
    private final InvoiceService invoiceService;
    private final PaymentService paymentService;
    private final SubscriptionStateMachine stateMachine;

    @Transactional
    public BillingRunDto executeRecurringBilling(UUID organizationId, LocalDate asOfDate, BillingRunType runType) {
        LocalDate targetDate = asOfDate != null ? asOfDate : LocalDate.now();

        // 1. Initialize Billing Run Record
        BillingRun billingRun = BillingRun.builder()
            .runType(runType != null ? runType : BillingRunType.AUTOMATED_RECURRING)
            .status(BillingRunStatus.RUNNING)
            .targetDate(targetDate)
            .subscriptionsProcessed(0)
            .invoicesCreated(0)
            .paymentsCollected(0)
            .paymentsFailed(0)
            .totalAmountCollected(BigDecimal.ZERO)
            .startedAt(Instant.now())
            .build();
        billingRun.setOrganizationId(organizationId);
        billingRun = billingRunRepository.save(billingRun);

        // Ensure Tenant Context is set for tenant operations
        UUID previousTenant = TenantContext.getTenantId();
        TenantContext.setTenantId(organizationId);

        try {
            List<Subscription> dueSubscriptions = subscriptionRepository.findDueForRecurringBilling(organizationId, targetDate);
            log.info("Found {} due subscriptions for recurring billing in org {} as of {}",
                dueSubscriptions.size(), organizationId, targetDate);

            int processed = 0;
            int invoicesCreated = 0;
            int paymentsCollected = 0;
            int paymentsFailed = 0;
            BigDecimal totalCollected = BigDecimal.ZERO;

            for (Subscription sub : dueSubscriptions) {
                processed++;

                LocalDate periodStart = sub.getNextBillingDate() != null ? sub.getNextBillingDate() : sub.getEndDate().plusDays(1);
                LocalDate periodEnd = calculateNextPeriodEnd(periodStart, sub);

                Plan plan = planRepository.findByOrganizationIdAndId(organizationId, sub.getPlanId()).orElse(null);
                if (plan == null) {
                    log.warn("Plan {} not found for subscription {}. Skipping.", sub.getPlanId(), sub.getId());
                    continue;
                }

                // Check for existing invoice for this period to guarantee idempotency
                boolean invoiceExists = invoiceRepository.findByOrganizationIdAndSubscriptionId(organizationId, sub.getId())
                    .stream()
                    .anyMatch(inv -> periodStart.equals(inv.getBillingPeriodStart()) && inv.getStatus() != InvoiceStatus.VOID);

                if (invoiceExists) {
                    log.info("Invoice already exists for subscription {} period starting {}. Skipping generation.", sub.getId(), periodStart);
                    continue;
                }

                // Create Invoice for the renewal period
                CreateInvoiceItemRequest itemReq = CreateInvoiceItemRequest.builder()
                    .description(String.format("Recurring Renewal: %s (%s to %s)", plan.getName(), periodStart, periodEnd))
                    .quantity(1)
                    .unitPrice(sub.getPrice() != null ? sub.getPrice() : plan.getPrice())
                    .build();

                CreateInvoiceRequest invReq = CreateInvoiceRequest.builder()
                    .customerId(sub.getCustomerId())
                    .subscriptionId(sub.getId())
                    .items(List.of(itemReq))
                    .currency(sub.getCurrency() != null ? sub.getCurrency() : plan.getCurrency())
                    .issueDate(targetDate)
                    .dueDate(periodStart)
                    .billingPeriodStart(periodStart)
                    .billingPeriodEnd(periodEnd)
                    .notes("Automated recurring billing invoice for " + plan.getName())
                    .build();

                InvoiceDto createdInvoice = invoiceService.createInvoice(invReq);
                invoicesCreated++;

                // Attempt Automatic Settlement via default Gateway
                boolean paymentSucceeded = false;
                try {
                    String idempotencyKey = String.format("rec-pay-%s-%s", sub.getId(), periodStart);
                    ProcessPaymentRequest payReq = ProcessPaymentRequest.builder()
                        .invoiceId(createdInvoice.getId())
                        .amount(createdInvoice.getTotalAmount())
                        .paymentMethod(PaymentMethod.STRIPE)
                        .idempotencyKey(idempotencyKey)
                        .notes("Automated recurring renewal charge")
                        .build();

                    paymentService.processPayment(payReq);
                    paymentSucceeded = true;
                    paymentsCollected++;
                    totalCollected = totalCollected.add(createdInvoice.getTotalAmount());
                } catch (Exception ex) {
                    log.warn("Automatic recurring payment attempt failed for invoice {}: {}", createdInvoice.getId(), ex.getMessage());
                    paymentsFailed++;
                }

                if (paymentSucceeded) {
                    // Advance subscription validity
                    sub.setEndDate(periodEnd);
                    sub.setNextBillingDate(periodEnd.plusDays(1));
                    sub.setGracePeriodEndDate(periodEnd.plusDays(sub.getGracePeriodDays()));
                    stateMachine.transition(sub, SubscriptionStatus.ACTIVE, "Automated recurring renewal succeeded for period " + periodStart + " to " + periodEnd);
                    subscriptionRepository.save(sub);
                } else {
                    // Create Dunning Case and transition to EXPIRING (within grace period)
                    LocalDate graceEnd = periodStart.plusDays(sub.getGracePeriodDays());
                    DunningCase dCase = DunningCase.builder()
                        .subscriptionId(sub.getId())
                        .invoiceId(createdInvoice.getId())
                        .customerId(sub.getCustomerId())
                        .status(DunningStatus.OPEN)
                        .attemptCount(1)
                        .maxAttempts(3)
                        .nextRetryAt(Instant.now().plus(Duration.ofHours(24)))
                        .lastAttemptAt(Instant.now())
                        .lastErrorMessage("Initial recurring charge failed or pending payment.")
                        .gracePeriodEndDate(graceEnd)
                        .build();
                    dCase.setOrganizationId(organizationId);
                    dunningCaseRepository.save(dCase);

                    if (sub.getStatus() == SubscriptionStatus.ACTIVE) {
                        stateMachine.transition(sub, SubscriptionStatus.EXPIRING, "Renewal invoice unpaid; entered grace period until " + graceEnd);
                        subscriptionRepository.save(sub);
                    }
                }
            }

            billingRun.setSubscriptionsProcessed(processed);
            billingRun.setInvoicesCreated(invoicesCreated);
            billingRun.setPaymentsCollected(paymentsCollected);
            billingRun.setPaymentsFailed(paymentsFailed);
            billingRun.setTotalAmountCollected(totalCollected);
            billingRun.setStatus(BillingRunStatus.COMPLETED);
            billingRun.setCompletedAt(Instant.now());
            BillingRun savedRun = billingRunRepository.save(billingRun);

            log.info("Completed billing run {} for org {}: {} processed, {} invoices, {} paid, {} failed",
                savedRun.getId(), organizationId, processed, invoicesCreated, paymentsCollected, paymentsFailed);

            return mapToDto(savedRun);

        } catch (Exception e) {
            log.error("Fatal error during billing run {} for org {}", billingRun.getId(), organizationId, e);
            billingRun.setStatus(BillingRunStatus.FAILED);
            billingRun.setErrorSummary(e.getMessage());
            billingRun.setCompletedAt(Instant.now());
            billingRunRepository.save(billingRun);
            throw e;
        } finally {
            TenantContext.setTenantId(previousTenant);
        }
    }

    public LocalDate calculateNextPeriodEnd(LocalDate periodStart, Subscription sub) {
        if (sub.getBillingCycle() == BillingCycle.MONTHLY) {
            return periodStart.plusMonths(sub.getIntervalCount()).minusDays(1);
        } else if (sub.getBillingCycle() == BillingCycle.WEEKLY) {
            return periodStart.plusWeeks(sub.getIntervalCount()).minusDays(1);
        } else if (sub.getBillingCycle() == BillingCycle.ANNUAL) {
            return periodStart.plusYears(sub.getIntervalCount()).minusDays(1);
        } else {
            return periodStart.plusDays(Math.max(1, sub.getDurationDays()) - 1);
        }
    }

    public BillingRunDto mapToDto(BillingRun run) {
        return BillingRunDto.builder()
            .id(run.getId())
            .organizationId(run.getOrganizationId())
            .runType(run.getRunType())
            .status(run.getStatus())
            .targetDate(run.getTargetDate())
            .subscriptionsProcessed(run.getSubscriptionsProcessed())
            .invoicesCreated(run.getInvoicesCreated())
            .paymentsCollected(run.getPaymentsCollected())
            .paymentsFailed(run.getPaymentsFailed())
            .totalAmountCollected(run.getTotalAmountCollected())
            .errorSummary(run.getErrorSummary())
            .startedAt(run.getStartedAt())
            .completedAt(run.getCompletedAt())
            .build();
    }
}

