package com.matrixova.plan.domain;

import com.matrixova.shared.domain.TenantBaseEntity;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "plans", uniqueConstraints = {
    @UniqueConstraint(name = "uk_plans_org_code", columnNames = {"organization_id", "code"})
})
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Plan extends TenantBaseEntity {

    @Column(name = "name", nullable = false, length = 255)
    private String name;

    @Column(name = "code", nullable = false, length = 50)
    private String code;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(name = "billing_cycle", nullable = false, length = 50)
    private BillingCycle billingCycle;

    @Builder.Default
    @Column(name = "interval_count", nullable = false)
    private int intervalCount = 1;

    @Column(name = "duration_days", nullable = false)
    private int durationDays;

    @Column(name = "price", nullable = false, precision = 12, scale = 2)
    private BigDecimal price;

    @Column(name = "currency", nullable = false, length = 3)
    private String currency;

    @Builder.Default
    @Column(name = "grace_period_days", nullable = false)
    private int gracePeriodDays = 3;

    @Builder.Default
    @Column(name = "max_freezes_allowed", nullable = false)
    private int maxFreezesAllowed = 1;

    @Builder.Default
    @Column(name = "max_freeze_days_total", nullable = false)
    private int maxFreezeDaysTotal = 30;

    @Builder.Default
    @Column(name = "is_active", nullable = false)
    private boolean isActive = true;

    @Builder.Default
    @OneToMany(mappedBy = "plan", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private List<PlanFeature> features = new ArrayList<>();

    public void addFeature(PlanFeature feature) {
        features.add(feature);
        feature.setPlan(this);
    }

    public void removeFeature(PlanFeature feature) {
        features.remove(feature);
        feature.setPlan(null);
    }
}
