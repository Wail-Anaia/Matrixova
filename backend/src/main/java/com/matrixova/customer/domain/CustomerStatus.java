package com.matrixova.customer.domain;

public enum CustomerStatus {
    ACTIVE,
    INACTIVE,
    SUSPENDED,
    ARCHIVED;

    public boolean canTransitionTo(CustomerStatus target) {
        if (this == target) return true;
        if (this == ARCHIVED) {
            // Once archived, can be reactivated to ACTIVE or INACTIVE
            return target == ACTIVE || target == INACTIVE;
        }
        return true;
    }
}
