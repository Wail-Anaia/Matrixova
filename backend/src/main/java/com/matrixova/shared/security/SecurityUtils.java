package com.matrixova.shared.security;

import com.matrixova.shared.exception.BusinessException;
import com.matrixova.shared.multitenancy.TenantContext;
import org.springframework.http.HttpStatus;

import java.util.UUID;

public final class SecurityUtils {

    private SecurityUtils() {
    }

    public static UUID getRequiredTenantId() {
        UUID tenantId = TenantContext.getTenantId();
        if (tenantId == null) {
            throw new BusinessException("Tenant context is missing or inactive for this operation", "TENANT_CONTEXT_REQUIRED", HttpStatus.FORBIDDEN);
        }
        return tenantId;
    }

    public static UUID getRequiredUserId() {
        UUID userId = TenantContext.getUserId();
        if (userId == null) {
            throw new BusinessException("User context is missing or unauthenticated", "AUTHENTICATION_REQUIRED", HttpStatus.UNAUTHORIZED);
        }
        return userId;
    }
}
