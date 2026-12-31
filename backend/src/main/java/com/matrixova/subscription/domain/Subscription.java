package com.matrixova.subscription.domain;

import com.matrixova.plan.domain.BillingCycle;
import com.matrixova.shared.domain.TenantBaseEntity;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "subscriptions", uniqueConstraints = {
    @UniqueConstraint(name = "uk_subscriptions_org_number", columnNames = {"organization_id", "subscription_number"})
})
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Subscription extends TenantBaseEntity {

    @Column(name = "customer_id", nullable = false)
    private UUID customerId;

    @Column(name = "plan_id", nullable = false)
    private UUID planId;

    @Column(name = "subscription_number", length = 50)
    private String subscriptionNumber;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 50)
    private SubscriptionStatus status;

    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;

    @Column(name = "end_date", nullable = false)
    private LocalDate endDate;

    @Column(name = "next_billing_date")
    private LocalDate nextBillingDate;

    @Builder.Default
    @Column(name = "auto_renew", nullable = false)
    private boolean autoRenew = false;

    @Column(name = "grace_period_end_date")
    private LocalDate gracePeriodEndDate;

    @Column(name = "paused_at")
    private Instant pausedAt;

    @Column(name = "pause_resume_date")
    private LocalDate pauseResumeDate;

    @Column(name = "cancelled_at")
    private Instant cancelledAt;

    @Column(name = "cancellation_reason", columnDefinition = "TEXT")
    private String cancellationReason;

    @Builder.Default
    @Column(name = "freeze_count_used", nullable = false)
    private int freezeCountUsed = 0;

    @Builder.Default
    @Column(name = "freeze_days_used", nullable = false)
    private int freezeDaysUsed = 0;

    // Commercial Terms Snapshots
    @Column(name = "price", nullable = false, precision = 12, scale = 2)
    private BigDecimal price;

    @Column(name = "currency", nullable = false, length = 3)
    private String currency;

    @Enumerated(EnumType.STRING)
    @Column(name = "billing_cycle", nullable = false, length = 50)
    private BillingCycle billingCycle;

    @Builder.Default
    @Column(name = "interval_count", nullable = false)
    private int intervalCount = 1;

    @Column(name = "duration_days", nullable = false)
    private int durationDays;

    @Builder.Default
    @Column(name = "max_freezes_allowed", nullable = false)
    private int maxFreezesAllowed = 1;

    @Builder.Default
    @Column(name = "max_freeze_days_total", nullable = false)
    private int maxFreezeDaysTotal = 30;

    @Builder.Default
    @Column(name = "grace_period_days", nullable = false)
    private int gracePeriodDays = 3;

    @Version
    @Column(name = "version", nullable = false)
    private Long version;

    @Builder.Default
    @OneToMany(mappedBy = "subscription", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private List<SubscriptionFreeze> freezes = new ArrayList<>();

    @Builder.Default
    @OneToMany(mappedBy = "subscription", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private List<SubscriptionHistory> history = new ArrayList<>();

    public boolean isActive() {
        return status == SubscriptionStatus.ACTIVE;
    }

    public boolean isPaused() {
        return status == SubscriptionStatus.PAUSED;
    }

    public boolean isCancelled() {
        return status == SubscriptionStatus.CANCELLED;
    }

    public void addFreeze(SubscriptionFreeze freeze) {
        freezes.add(freeze);
        freeze.setSubscription(this);
    }

    public void addHistory(SubscriptionHistory entry) {
        history.add(entry);
        entry.setSubscription(this);
    }
}
