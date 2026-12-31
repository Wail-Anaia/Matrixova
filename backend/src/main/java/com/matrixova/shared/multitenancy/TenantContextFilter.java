package com.matrixova.shared.multitenancy;

import com.matrixova.membership.domain.OrganizationMembership;
import com.matrixova.membership.repository.OrganizationMembershipRepository;
import com.matrixova.rbac.domain.Permission;
import com.matrixova.rbac.domain.Role;
import com.matrixova.shared.security.JwtService;
import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Component
@RequiredArgsConstructor
public class TenantContextFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final OrganizationMembershipRepository membershipRepository;

    @Override
    protected void doFilterInternal(
        @NonNull HttpServletRequest request,
        @NonNull HttpServletResponse response,
        @NonNull FilterChain filterChain
    ) throws ServletException, IOException {

        String authHeader = request.getHeader("Authorization");
        String requestedOrgHeader = request.getHeader("X-Organization-Id");
        if (requestedOrgHeader == null || requestedOrgHeader.isBlank()) {
            requestedOrgHeader = request.getHeader("X-Tenant-Id");
        }

        try {
            if (authHeader != null && authHeader.startsWith("Bearer ")) {
                String token = authHeader.substring(7);
                try {
                    Claims claims = jwtService.parseAndValidateToken(token);
                    UUID userId = UUID.fromString(claims.getSubject());
                    String email = claims.get("email", String.class);

                    UUID activeOrgId = null;
                    UUID membershipId = null;
                    boolean isOwner = false;
                    Set<String> roles = new HashSet<>();
                    Set<String> permissions = new HashSet<>();

                    // If client supplied X-Organization-Id header, verify user actually has access to that org
                    if (requestedOrgHeader != null && !requestedOrgHeader.isBlank()) {
                        try {
                            UUID requestedOrgId = UUID.fromString(requestedOrgHeader.trim());
                            Optional<OrganizationMembership> membershipOpt = membershipRepository
                                .findByUserIdAndOrganizationId(userId, requestedOrgId);

                            if (membershipOpt.isPresent() && "ACTIVE".equals(membershipOpt.get().getStatus())) {
                                OrganizationMembership mem = membershipOpt.get();
                                activeOrgId = requestedOrgId;
                                membershipId = mem.getId();
                                isOwner = mem.isOwner();
                                roles = mem.getRoles().stream().map(Role::getCode).collect(Collectors.toSet());
                                permissions = mem.getRoles().stream()
                                    .flatMap(r -> r.getPermissions().stream())
                                    .map(Permission::getCode)
                                    .collect(Collectors.toSet());
                            } else {
                                log.warn("User {} attempted unauthorized access to organization {}", userId, requestedOrgId);
                                response.sendError(HttpServletResponse.SC_FORBIDDEN, "Access denied to requested organization");
                                return;
                            }
                        } catch (IllegalArgumentException e) {
                            response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Invalid X-Organization-Id format");
                            return;
                        }
                    } else {
                        // Use default claims from the JWT token
                        String orgIdStr = claims.get("org_id", String.class);
                        if (orgIdStr != null) {
                            activeOrgId = UUID.fromString(orgIdStr);
                        }
                        String memIdStr = claims.get("membership_id", String.class);
                        if (memIdStr != null) {
                            membershipId = UUID.fromString(memIdStr);
                        }
                        Boolean isOwnerClaim = claims.get("is_owner", Boolean.class);
                        isOwner = isOwnerClaim != null && isOwnerClaim;

                        List<?> rolesList = claims.get("roles", List.class);
                        if (rolesList != null) {
                            roles = rolesList.stream().map(Object::toString).collect(Collectors.toSet());
                        }
                        List<?> permList = claims.get("permissions", List.class);
                        if (permList != null) {
                            permissions = permList.stream().map(Object::toString).collect(Collectors.toSet());
                        }
                    }

                    // Populate ThreadLocal TenantContext
                    TenantContext.set(TenantContext.TenantContextData.builder()
                        .userId(userId)
                        .userEmail(email)
                        .organizationId(activeOrgId)
                        .membershipId(membershipId)
                        .isOwner(isOwner)
                        .roles(roles)
                        .permissions(permissions)
                        .build());

                    // Build Spring Security Authorities
                    List<SimpleGrantedAuthority> authorities = new ArrayList<>();
                    for (String role : roles) {
                        authorities.add(new SimpleGrantedAuthority("ROLE_" + role));
                    }
                    for (String perm : permissions) {
                        authorities.add(new SimpleGrantedAuthority(perm));
                    }

                    UsernamePasswordAuthenticationToken authentication =
                        new UsernamePasswordAuthenticationToken(email, null, authorities);
                    SecurityContextHolder.getContext().setAuthentication(authentication);

                } catch (Exception e) {
                    log.debug("JWT token validation failed: {}", e.getMessage());
                    // Unauthenticated request continues to filter chain (Spring Security will permit or deny)
                }
            }

            filterChain.doFilter(request, response);

        } finally {
            // CRITICAL: Prevent ThreadLocal leakage in thread pool
            TenantContext.clear();
        }
    }
}
