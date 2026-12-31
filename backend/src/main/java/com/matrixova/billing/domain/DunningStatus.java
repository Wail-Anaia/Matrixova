package com.matrixova.billing.domain;

public enum DunningStatus {
    OPEN,
    IN_GRACE_PERIOD,
    RETRYING,
    EXHAUSTED,
    RESOLVED,
    CANCELLED
}

