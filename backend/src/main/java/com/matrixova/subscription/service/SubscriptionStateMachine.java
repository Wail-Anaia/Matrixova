package com.matrixova.subscription.service;

import com.matrixova.shared.exception.BusinessException;
import com.matrixova.shared.multitenancy.TenantContext;
import com.matrixova.subscription.domain.Subscription;
import com.matrixova.subscription.domain.SubscriptionHistory;
import com.matrixova.subscription.domain.SubscriptionStatus;
import com.matrixova.subscription.repository.SubscriptionHistoryRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class SubscriptionStateMachine {

    private final SubscriptionHistoryRepository historyRepository;

    /**
     * Executes a validated legal state transition and records an immutable history entry.
     */
    public void transition(Subscription subscription, SubscriptionStatus targetStatus, String reason) {
        SubscriptionStatus currentStatus = subscription.getStatus();

        if (currentStatus == targetStatus) {
            log.debug("Subscription {} is already in status {}, transition is a no-op.", subscription.getId(), targetStatus);
            return;
        }

        if (!currentStatus.canTransitionTo(targetStatus)) {
            throw new BusinessException(
                String.format("Illegal subscription state transition from %s to %s for subscription %s.",
                    currentStatus, targetStatus, subscription.getId()),
                "INVALID_STATE_TRANSITION",
                HttpStatus.BAD_REQUEST
            );
        }

        UUID actorId = TenantContext.getUserId();

        subscription.setStatus(targetStatus);

        SubscriptionHistory historyEntry = SubscriptionHistory.builder()
            .subscription(subscription)
            .fromStatus(currentStatus)
            .toStatus(targetStatus)
            .reason(reason)
            .changedBy(actorId)
            .build();

        subscription.addHistory(historyEntry);
        historyRepository.save(historyEntry);

        log.info("Subscription {} transitioned from {} -> {} [Reason: {}]",
            subscription.getId(), currentStatus, targetStatus, reason);
    }
}
