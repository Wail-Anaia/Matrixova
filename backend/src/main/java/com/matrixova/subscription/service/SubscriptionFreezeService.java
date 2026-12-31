package com.matrixova.subscription.service;

import com.matrixova.shared.exception.BusinessException;
import com.matrixova.shared.multitenancy.TenantContext;
import com.matrixova.subscription.domain.Subscription;
import com.matrixova.subscription.domain.SubscriptionFreeze;
import com.matrixova.subscription.domain.SubscriptionStatus;
import com.matrixova.subscription.dto.PauseSubscriptionRequest;
import com.matrixova.subscription.repository.SubscriptionFreezeRepository;
import com.matrixova.subscription.repository.SubscriptionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class SubscriptionFreezeService {

    private final SubscriptionRepository subscriptionRepository;
    private final SubscriptionFreezeRepository freezeRepository;
    private final SubscriptionStateMachine stateMachine;

    /**
     * Freezes/pauses an active subscription with quota validation and atomic date extension.
     */
    @Transactional
    public Subscription pauseSubscription(Subscription subscription, PauseSubscriptionRequest request) {
        if (subscription.getStatus() != SubscriptionStatus.ACTIVE) {
            throw new BusinessException(
                "Only ACTIVE subscriptions can be paused/frozen. Current status: " + subscription.getStatus(),
                "INVALID_SUBSCRIPTION_STATE_FOR_FREEZE",
                HttpStatus.BAD_REQUEST
            );
        }

        LocalDate startDate = request.getFreezeStartDate() != null ? request.getFreezeStartDate() : LocalDate.now();
        LocalDate endDate = request.getFreezeEndDate();

        if (endDate == null) {
            int days = request.getFreezeDays() != null && request.getFreezeDays() > 0 ? request.getFreezeDays() : 14;
            endDate = startDate.plusDays(days - 1);
        }

        if (endDate.isBefore(startDate)) {
            throw new BusinessException(
                "Freeze end date cannot be before freeze start date.",
                "INVALID_FREEZE_DATE_RANGE",
                HttpStatus.BAD_REQUEST
            );
        }

        long freezeDays = ChronoUnit.DAYS.between(startDate, endDate) + 1;

        // Quota Checks
        if (subscription.getFreezeCountUsed() >= subscription.getMaxFreezesAllowed()) {
            throw new BusinessException(
                String.format("Subscription has reached maximum allowed freeze count (%d of %d used).",
                    subscription.getFreezeCountUsed(), subscription.getMaxFreezesAllowed()),
                "FREEZE_COUNT_QUOTA_EXCEEDED",
                HttpStatus.BAD_REQUEST
            );
        }

        if (subscription.getFreezeDaysUsed() + freezeDays > subscription.getMaxFreezeDaysTotal()) {
            throw new BusinessException(
                String.format("Requested freeze duration of %d days exceeds remaining freeze quota (%d of %d days available).",
                    freezeDays, (subscription.getMaxFreezeDaysTotal() - subscription.getFreezeDaysUsed()), subscription.getMaxFreezeDaysTotal()),
                "FREEZE_DAYS_QUOTA_EXCEEDED",
                HttpStatus.BAD_REQUEST
            );
        }

        // Check for overlapping active freeze periods
        boolean overlap = freezeRepository.existsBySubscriptionIdAndActualResumeDateIsNullAndFreezeStartDateLessThanEqualAndFreezeEndDateGreaterThanEqual(
            subscription.getId(), endDate, startDate
        );
        if (overlap) {
            throw new BusinessException(
                "An active or overlapping freeze already exists for this subscription period.",
                "OVERLAPPING_FREEZE_PERIOD",
                HttpStatus.BAD_REQUEST
            );
        }

        UUID actorId = TenantContext.getUserId();

        SubscriptionFreeze freeze = SubscriptionFreeze.builder()
            .subscription(subscription)
            .freezeStartDate(startDate)
            .freezeEndDate(endDate)
            .reason(request.getReason() != null ? request.getReason() : "Customer requested freeze")
            .approvedBy(actorId)
            .build();

        subscription.addFreeze(freeze);
        freezeRepository.save(freeze);

        // Atomic extension of subscription end date & grace period
        subscription.setEndDate(subscription.getEndDate().plusDays(freezeDays));
        if (subscription.getGracePeriodEndDate() != null) {
            subscription.setGracePeriodEndDate(subscription.getGracePeriodEndDate().plusDays(freezeDays));
        }

        subscription.setFreezeCountUsed(subscription.getFreezeCountUsed() + 1);
        subscription.setFreezeDaysUsed(subscription.getFreezeDaysUsed() + (int) freezeDays);
        subscription.setPausedAt(Instant.now());
        subscription.setPauseResumeDate(endDate.plusDays(1));

        stateMachine.transition(subscription, SubscriptionStatus.PAUSED, "Subscription frozen until " + endDate);

        return subscriptionRepository.save(subscription);
    }

    /**
     * Resumes a paused subscription idempotently, adjusting unconsumed freeze days if resumed early.
     */
    @Transactional
    public Subscription resumeSubscription(Subscription subscription, String resumeReason) {
        if (subscription.getStatus() == SubscriptionStatus.ACTIVE) {
            log.info("Subscription {} is already ACTIVE. Idempotent resume request.", subscription.getId());
            return subscription;
        }

        if (subscription.getStatus() != SubscriptionStatus.PAUSED) {
            throw new BusinessException(
                "Cannot resume subscription from status " + subscription.getStatus() + ". Only PAUSED subscriptions can be resumed.",
                "INVALID_SUBSCRIPTION_STATE_FOR_RESUME",
                HttpStatus.BAD_REQUEST
            );
        }

        LocalDate today = LocalDate.now();

        // Close any open freeze records
        List<SubscriptionFreeze> freezes = freezeRepository.findBySubscriptionIdOrderByFreezeStartDateDesc(subscription.getId());
        for (SubscriptionFreeze freeze : freezes) {
            if (freeze.getActualResumeDate() == null) {
                freeze.setActualResumeDate(today);
                freezeRepository.save(freeze);

                // If resumed early before scheduled freezeEndDate, adjust unconsumed extension days
                if (today.isBefore(freeze.getFreezeEndDate())) {
                    long originalFreezeDays = ChronoUnit.DAYS.between(freeze.getFreezeStartDate(), freeze.getFreezeEndDate()) + 1;
                    long effectiveFreezeDays = Math.max(1, ChronoUnit.DAYS.between(freeze.getFreezeStartDate(), today) + 1);
                    long unconsumedDays = originalFreezeDays - effectiveFreezeDays;

                    if (unconsumedDays > 0) {
                        subscription.setEndDate(subscription.getEndDate().minusDays(unconsumedDays));
                        if (subscription.getGracePeriodEndDate() != null) {
                            subscription.setGracePeriodEndDate(subscription.getGracePeriodEndDate().minusDays(unconsumedDays));
                        }
                        subscription.setFreezeDaysUsed(Math.max(0, subscription.getFreezeDaysUsed() - (int) unconsumedDays));
                        log.info("Subscription {} resumed early on {}. Returned {} unconsumed freeze days.",
                            subscription.getId(), today, unconsumedDays);
                    }
                }
                break;
            }
        }

        subscription.setPausedAt(null);
        subscription.setPauseResumeDate(null);

        stateMachine.transition(subscription, SubscriptionStatus.ACTIVE, resumeReason != null ? resumeReason : "Subscription resumed");

        return subscriptionRepository.save(subscription);
    }
}
