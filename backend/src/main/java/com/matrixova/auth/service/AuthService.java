package com.matrixova.auth.service;

import com.matrixova.auth.domain.RefreshToken;
import com.matrixova.auth.dto.*;
import com.matrixova.auth.repository.RefreshTokenRepository;
import com.matrixova.identity.domain.User;
import com.matrixova.identity.repository.UserRepository;
import com.matrixova.membership.domain.OrganizationMembership;
import com.matrixova.membership.repository.OrganizationMembershipRepository;
import com.matrixova.organization.domain.Organization;
import com.matrixova.organization.repository.OrganizationRepository;
import com.matrixova.rbac.domain.Permission;
import com.matrixova.rbac.domain.Role;
import com.matrixova.rbac.repository.PermissionRepository;
import com.matrixova.rbac.repository.RoleRepository;
import com.matrixova.shared.exception.BusinessException;
import com.matrixova.shared.multitenancy.TenantContext;
import com.matrixova.shared.security.JwtService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final OrganizationRepository organizationRepository;
    private final OrganizationMembershipRepository membershipRepository;
    private final RoleRepository roleRepository;
    private final PermissionRepository permissionRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final TokenRevocationService tokenRevocationService;

    private static final String[] DEFAULT_SYSTEM_PERMISSIONS = {
        "CUSTOMER_VIEW", "CUSTOMER_CREATE", "CUSTOMER_UPDATE", "CUSTOMER_DELETE",
        "SUBSCRIPTION_VIEW", "SUBSCRIPTION_CREATE", "SUBSCRIPTION_FREEZE", "SUBSCRIPTION_CANCEL", "SUBSCRIPTION_RENEW",
        "PAYMENT_VIEW", "PAYMENT_CREATE", "PAYMENT_REFUND",
        "INVOICE_VIEW", "INVOICE_CREATE", "INVOICE_VOID",
        "ATTENDANCE_CHECKIN", "ATTENDANCE_VIEW",
        "BRANCH_VIEW", "BRANCH_MANAGE",
        "SETTINGS_VIEW", "SETTINGS_MANAGE",
        "REPORT_VIEW", "EMPLOYEE_MANAGE"
    };

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String email = request.getEmail().trim().toLowerCase();

        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new BusinessException("User with this email already exists", "EMAIL_ALREADY_EXISTS", HttpStatus.CONFLICT);
        }

        // 1. Create Global User
        User user = User.builder()
            .email(email)
            .passwordHash(passwordEncoder.encode(request.getPassword()))
            .firstName(request.getFirstName().trim())
            .lastName(request.getLastName().trim())
            .isActive(true)
            .emailVerified(false)
            .build();
        user = userRepository.save(user);

        // 2. Generate unique slug for Organization
        String rawSlug = (request.getOrganizationSlug() != null && !request.getOrganizationSlug().isBlank())
            ? request.getOrganizationSlug().trim().toLowerCase()
            : request.getOrganizationName().trim().toLowerCase().replaceAll("[^a-z0-9]+", "-");
        rawSlug = rawSlug.replaceAll("^-+|-+$", "");
        if (rawSlug.isBlank()) {
            rawSlug = "org-" + UUID.randomUUID().toString().substring(0, 8);
        }
        String finalSlug = rawSlug;
        int counter = 1;
        while (organizationRepository.existsBySlugIgnoreCase(finalSlug)) {
            finalSlug = rawSlug + "-" + counter++;
        }

        // 3. Create Tenant Organization
        Organization organization = Organization.builder()
            .name(request.getOrganizationName().trim())
            .slug(finalSlug)
            .currency(request.getCurrency() != null ? request.getCurrency().toUpperCase() : "USD")
            .timezone(request.getTimezone() != null ? request.getTimezone() : "UTC")
            .locale("en")
            .status("ACTIVE")
            .build();
        organization = organizationRepository.save(organization);

        // 4. Seed system permissions if missing
        Set<Permission> allPermissions = seedPermissionsIfMissing();

        // 5. Create default ORGANIZATION_OWNER role for this tenant
        Role ownerRole = Role.builder()
            .organizationId(organization.getId())
            .name("Organization Owner")
            .code("ORGANIZATION_OWNER")
            .description("Full administrative control over organization")
            .isSystem(true)
            .permissions(new HashSet<>(allPermissions))
            .build();
        ownerRole = roleRepository.save(ownerRole);

        // 6. Create Organization Membership linking User <-> Organization
        Set<Role> roles = new HashSet<>();
        roles.add(ownerRole);

        OrganizationMembership membership = OrganizationMembership.builder()
            .user(user)
            .organization(organization)
            .isOwner(true)
            .status("ACTIVE")
            .roles(roles)
            .build();
        membership = membershipRepository.save(membership);

        return createAuthResponse(user, organization, membership);
    }

    @Transactional
    public AuthResponse login(LoginRequest request) {
        String email = request.getEmail().trim().toLowerCase();

        User user = userRepository.findByEmailIgnoreCase(email)
            .orElseThrow(() -> new BusinessException("Invalid email or password", "INVALID_CREDENTIALS", HttpStatus.UNAUTHORIZED));

        if (!passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            throw new BusinessException("Invalid email or password", "INVALID_CREDENTIALS", HttpStatus.UNAUTHORIZED);
        }

        if (!user.isActive()) {
            throw new BusinessException("Your account is currently disabled", "ACCOUNT_DISABLED", HttpStatus.FORBIDDEN);
        }

        List<OrganizationMembership> memberships = membershipRepository.findByUserId(user.getId());
        if (memberships.isEmpty()) {
            throw new BusinessException("No active organization memberships found for this account", "NO_MEMBERSHIPS", HttpStatus.FORBIDDEN);
        }

        OrganizationMembership activeMembership;
        if (request.getOrganizationId() != null) {
            activeMembership = memberships.stream()
                .filter(m -> m.getOrganization().getId().equals(request.getOrganizationId()))
                .findFirst()
                .orElseThrow(() -> new BusinessException("Access denied to requested organization", "ACCESS_DENIED", HttpStatus.FORBIDDEN));
        } else {
            activeMembership = memberships.get(0);
        }

        if (!"ACTIVE".equalsIgnoreCase(activeMembership.getStatus()) || !"ACTIVE".equalsIgnoreCase(activeMembership.getOrganization().getStatus())) {
            throw new BusinessException("Organization membership is suspended or inactive", "MEMBERSHIP_INACTIVE", HttpStatus.FORBIDDEN);
        }

        return createAuthResponse(user, activeMembership.getOrganization(), activeMembership);
    }

    @Transactional
    public AuthResponse refreshToken(RefreshTokenRequest request) {
        String rawToken = request.getRefreshToken();
        String tokenHash = JwtService.hashToken(rawToken);

        RefreshToken token = refreshTokenRepository.findByTokenHash(tokenHash)
            .orElseThrow(() -> new BusinessException("Invalid refresh token", "INVALID_REFRESH_TOKEN", HttpStatus.UNAUTHORIZED));

        // Breach Detection: If token is already revoked, revoke the entire token family
        if (token.isRevoked()) {
            tokenRevocationService.revokeFamilyOnBreach(token.getFamilyId());
            throw new BusinessException("Refresh token was previously revoked. All active sessions invalidated.", "TOKEN_COMPROMISED", HttpStatus.UNAUTHORIZED);
        }

        if (token.isExpired()) {
            throw new BusinessException("Refresh token has expired. Please login again.", "REFRESH_TOKEN_EXPIRED", HttpStatus.UNAUTHORIZED);
        }

        User user = userRepository.findById(token.getUserId())
            .orElseThrow(() -> new BusinessException("User not found", "USER_NOT_FOUND", HttpStatus.UNAUTHORIZED));

        if (!user.isActive()) {
            throw new BusinessException("Account is disabled", "ACCOUNT_DISABLED", HttpStatus.FORBIDDEN);
        }

        OrganizationMembership membership = null;
        if (token.getOrganizationId() != null) {
            membership = membershipRepository.findByUserIdAndOrganizationId(user.getId(), token.getOrganizationId()).orElse(null);
        }
        if (membership == null) {
            List<OrganizationMembership> memberships = membershipRepository.findByUserId(user.getId());
            if (memberships.isEmpty()) {
                throw new BusinessException("No organization memberships found", "NO_MEMBERSHIPS", HttpStatus.FORBIDDEN);
            }
            membership = memberships.get(0);
        }

        // Rotate Refresh Token atomically
        String newRawRefreshToken = JwtService.generateSecureRandomToken();
        String newTokenHash = JwtService.hashToken(newRawRefreshToken);

        int updated = refreshTokenRepository.revokeAndReplaceAtomic(tokenHash, newTokenHash);
        if (updated == 0) {
            // Concurrent race condition: another thread already rotated this token
            tokenRevocationService.revokeFamilyOnBreach(token.getFamilyId());
            throw new BusinessException("Concurrent token rotation detected. Session invalidated.", "TOKEN_COMPROMISED", HttpStatus.UNAUTHORIZED);
        }

        RefreshToken newRefreshToken = RefreshToken.builder()
            .userId(user.getId())
            .organizationId(membership.getOrganization().getId())
            .tokenHash(newTokenHash)
            .familyId(token.getFamilyId())
            .expiresAt(Instant.now().plus(30, ChronoUnit.DAYS))
            .isRevoked(false)
            .build();
        refreshTokenRepository.save(newRefreshToken);

        Set<String> roleCodes = membership.getRoles().stream().map(Role::getCode).collect(Collectors.toSet());
        Set<String> permissionCodes = membership.getRoles().stream()
            .flatMap(r -> r.getPermissions().stream())
            .map(Permission::getCode)
            .collect(Collectors.toSet());

        String newAccessToken = jwtService.generateAccessToken(
            user.getId(),
            user.getEmail(),
            membership.getOrganization().getId(),
            membership.getId(),
            membership.isOwner(),
            roleCodes,
            permissionCodes
        );

        List<OrganizationMembership> allMemberships = membershipRepository.findByUserId(user.getId());

        return AuthResponse.builder()
            .accessToken(newAccessToken)
            .refreshToken(newRawRefreshToken)
            .tokenType("Bearer")
            .expiresInSeconds(15 * 60)
            .user(mapToUserDto(user))
            .activeOrganization(mapToOrgDto(membership.getOrganization()))
            .memberships(allMemberships.stream().map(this::mapToMembershipDto).collect(Collectors.toList()))
            .build();
    }

    @Transactional
    public void logout(String rawRefreshToken) {
        if (rawRefreshToken != null && !rawRefreshToken.isBlank()) {
            String tokenHash = JwtService.hashToken(rawRefreshToken.trim());
            refreshTokenRepository.findByTokenHash(tokenHash).ifPresent(token -> {
                token.setRevoked(true);
                refreshTokenRepository.save(token);
            });
        }
    }

    @Transactional(readOnly = true)
    public AuthResponse getCurrentUserContext() {
        UUID userId = TenantContext.getUserId();
        UUID orgId = TenantContext.getTenantId();

        if (userId == null) {
            throw new BusinessException("Unauthenticated session", "UNAUTHENTICATED", HttpStatus.UNAUTHORIZED);
        }

        User user = userRepository.findById(userId)
            .orElseThrow(() -> new BusinessException("User not found", "USER_NOT_FOUND", HttpStatus.NOT_FOUND));

        List<OrganizationMembership> memberships = membershipRepository.findByUserId(userId);
        Organization activeOrg = null;
        OrganizationMembership activeMembership = null;

        if (orgId != null) {
            activeMembership = memberships.stream()
                .filter(m -> m.getOrganization().getId().equals(orgId))
                .findFirst()
                .orElse(null);
        }
        if (activeMembership == null && !memberships.isEmpty()) {
            activeMembership = memberships.get(0);
        }
        if (activeMembership != null) {
            activeOrg = activeMembership.getOrganization();
        }

        return AuthResponse.builder()
            .user(mapToUserDto(user))
            .activeOrganization(activeOrg != null ? mapToOrgDto(activeOrg) : null)
            .memberships(memberships.stream().map(this::mapToMembershipDto).collect(Collectors.toList()))
            .build();
    }

    private AuthResponse createAuthResponse(User user, Organization organization, OrganizationMembership membership) {
        Set<String> roleCodes = membership.getRoles().stream().map(Role::getCode).collect(Collectors.toSet());
        Set<String> permissionCodes = membership.getRoles().stream()
            .flatMap(r -> r.getPermissions().stream())
            .map(Permission::getCode)
            .collect(Collectors.toSet());

        String accessToken = jwtService.generateAccessToken(
            user.getId(),
            user.getEmail(),
            organization.getId(),
            membership.getId(),
            membership.isOwner(),
            roleCodes,
            permissionCodes
        );

        String rawRefreshToken = JwtService.generateSecureRandomToken();
        String tokenHash = JwtService.hashToken(rawRefreshToken);
        UUID familyId = UUID.randomUUID();

        RefreshToken refreshToken = RefreshToken.builder()
            .userId(user.getId())
            .organizationId(organization.getId())
            .tokenHash(tokenHash)
            .familyId(familyId)
            .expiresAt(Instant.now().plus(30, ChronoUnit.DAYS))
            .isRevoked(false)
            .build();
        refreshTokenRepository.save(refreshToken);

        List<OrganizationMembership> allMemberships = membershipRepository.findByUserId(user.getId());

        return AuthResponse.builder()
            .accessToken(accessToken)
            .refreshToken(rawRefreshToken)
            .tokenType("Bearer")
            .expiresInSeconds(15 * 60)
            .user(mapToUserDto(user))
            .activeOrganization(mapToOrgDto(organization))
            .memberships(allMemberships.stream().map(this::mapToMembershipDto).collect(Collectors.toList()))
            .build();
    }

    private Set<Permission> seedPermissionsIfMissing() {
        Set<Permission> allPermissions = new HashSet<>();
        for (String code : DEFAULT_SYSTEM_PERMISSIONS) {
            String module = code.contains("_") ? code.substring(0, code.indexOf('_')) : "SYSTEM";
            Permission perm = permissionRepository.findByCode(code).orElseGet(() -> {
                Permission newPerm = Permission.builder()
                    .code(code)
                    .module(module)
                    .description("Permission for " + code.replace('_', ' ').toLowerCase())
                    .build();
                return permissionRepository.save(newPerm);
            });
            allPermissions.add(perm);
        }
        return allPermissions;
    }

    private UserDto mapToUserDto(User user) {
        return UserDto.builder()
            .id(user.getId())
            .email(user.getEmail())
            .firstName(user.getFirstName())
            .lastName(user.getLastName())
            .phone(user.getPhone())
            .avatarUrl(user.getAvatarUrl())
            .emailVerified(user.isEmailVerified())
            .build();
    }

    private OrganizationDto mapToOrgDto(Organization org) {
        return OrganizationDto.builder()
            .id(org.getId())
            .name(org.getName())
            .slug(org.getSlug())
            .currency(org.getCurrency())
            .timezone(org.getTimezone())
            .locale(org.getLocale())
            .logoUrl(org.getLogoUrl())
            .status(org.getStatus())
            .build();
    }

    private MembershipDto mapToMembershipDto(OrganizationMembership mem) {
        Set<String> roles = mem.getRoles().stream().map(Role::getCode).collect(Collectors.toSet());
        Set<String> permissions = mem.getRoles().stream()
            .flatMap(r -> r.getPermissions().stream())
            .map(Permission::getCode)
            .collect(Collectors.toSet());

        return MembershipDto.builder()
            .id(mem.getId())
            .organizationId(mem.getOrganization().getId())
            .organizationName(mem.getOrganization().getName())
            .organizationSlug(mem.getOrganization().getSlug())
            .isOwner(mem.isOwner())
            .status(mem.getStatus())
            .roles(roles)
            .permissions(permissions)
            .build();
    }
}
