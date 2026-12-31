package com.matrixova.plan.domain;

import com.matrixova.shared.domain.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "plan_features")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PlanFeature extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "plan_id", nullable = false)
    private Plan plan;

    @Column(name = "feature_name", nullable = false, length = 150)
    private String featureName;

    @Column(name = "feature_value", length = 255)
    private String featureValue;

    @Builder.Default
    @Column(name = "is_included", nullable = false)
    private boolean isIncluded = true;

    @Builder.Default
    @Column(name = "display_order", nullable = false)
    private int displayOrder = 0;
}
