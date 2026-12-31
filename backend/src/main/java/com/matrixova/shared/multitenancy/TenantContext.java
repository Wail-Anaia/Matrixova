package com.matrixova.shared.multitenancy;

import lombok.Builder;
import lombok.Getter;

import java.util.Collections;
import java.util.Set;
import java.util.UUID;

public final class TenantContext {

    private static final ThreadLocal<TenantContextData> CURRENT_TENANT = new ThreadLocal<>();

    private TenantContext() {
    }

    public static void set(TenantContextData data) {
        CURRENT_TENANT.set(data);
    }

    public static void setTenantId(UUID orgId) {
        if (orgId == null) {
            clear();
        } else {
            set(TenantContextData.builder().organizationId(orgId).build());
        }
    }

    public static TenantContextData get() {
        return CURRENT_TENANT.get();
    }

    public static UUID getTenantId() {
        TenantContextData data = CURRENT_TENANT.get();
        return data != null ? data.getOrganizationId() : null;
    }

    public static UUID getUserId() {
        TenantContextData data = CURRENT_TENANT.get();
        return data != null ? data.getUserId() : null;
    }

    public static UUID getMembershipId() {
        TenantContextData data = CURRENT_TENANT.get();
        return data != null ? data.getMembershipId() : null;
    }

    public static Set<String> getPermissions() {
        TenantContextData data = CURRENT_TENANT.get();
        return data != null ? data.getPermissions() : Collections.emptySet();
    }

    public static boolean hasPermission(String permission) {
        TenantContextData data = CURRENT_TENANT.get();
        return data != null && data.getPermissions().contains(permission);
    }

    public static void clear() {
        CURRENT_TENANT.remove();
    }

    @Getter
    @Builder
    public static class TenantContextData {
        private final UUID organizationId;
        private final UUID userId;
        private final UUID membershipId;
        private final String userEmail;
        private final boolean isOwner;
        private final Set<String> roles;
        private final Set<String> permissions;
    }
}
