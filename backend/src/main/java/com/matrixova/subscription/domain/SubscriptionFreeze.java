package com.matrixova.subscription.domain;

import com.matrixova.shared.domain.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "subscription_freezes")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SubscriptionFreeze extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "subscription_id", nullable = false)
    private Subscription subscription;

    @Column(name = "freeze_start_date", nullable = false)
    private LocalDate freezeStartDate;

    @Column(name = "freeze_end_date", nullable = false)
    private LocalDate freezeEndDate;

    @Column(name = "actual_resume_date")
    private LocalDate actualResumeDate;

    @Column(name = "reason", columnDefinition = "TEXT")
    private String reason;

    @Column(name = "approved_by")
    private UUID approvedBy;
}
