package com.matrixova.subscription.domain;

import java.util.EnumSet;
import java.util.Set;

public enum SubscriptionStatus {
    PENDING,
    ACTIVE,
    PAUSED,
    EXPIRING,
    EXPIRED,
    CANCELLED;

    public boolean canTransitionTo(SubscriptionStatus target) {
        if (this == target) {
            return true;
        }

        return switch (this) {
            case PENDING -> target == ACTIVE || target == CANCELLED;
            case ACTIVE -> target == PAUSED || target == EXPIRING || target == EXPIRED || target == CANCELLED;
            case PAUSED -> target == ACTIVE || target == CANCELLED;
            case EXPIRING -> target == ACTIVE || target == EXPIRED || target == CANCELLED;
            case EXPIRED, CANCELLED -> false; // Terminal states
        };
    }

    public boolean isTerminal() {
        return this == EXPIRED || this == CANCELLED;
    }

    public boolean isAccessGranted() {
        return this == ACTIVE || this == EXPIRING;
    }
}
