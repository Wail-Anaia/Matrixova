# Matrixova — Multi-Tenancy Architecture & Membership Model

## 1. Multi-Organization User Membership Model

Unlike naive SaaS designs that bind a user strictly to a single `users.organization_id`, Matrixova implements a decoupled **Membership Model**:

```text
┌─────────────────┐
│      User       │ (Global Identity: email, password_hash, MFA)
└────────┬────────┘
         │ 1..N
         ▼
┌─────────────────────────────────┐
│     OrganizationMembership      │ (Tenant Association: status, is_owner, branch)
└────────┬────────────────────────┘
         │ M..N
         ▼
┌─────────────────┐       ┌─────────────────┐
│      Role       │◄─────►│   Permission    │
└─────────────────┘       └─────────────────┘
```

### Advantages:
1. An organization owner can manage multiple independent gym franchises or business verticals.
2. A trainer/instructor can work across multiple organizations with distinct roles and schedules.
3. Platform support agents can assume tenant access under strict audit logging.
4. Seamless tenant switching in Angular Web & Flutter Mobile without re-authenticating.

---

## 2. Tenant Context Propagation Flow

```text
HTTP Request (Authorization: Bearer <JWT>, optional X-Organization-Id)
   │
   ▼
[JwtAuthenticationFilter]
   │ Validates signature, expiry, extracts User ID & default Org ID
   ▼
[TenantContextFilter]
   │ 1. Checks if X-Organization-Id requested; verifies user has active membership in that Org
   │ 2. Sets TenantContext.setCurrentTenant(orgId, membershipId, permissions) in ThreadLocal
   ▼
[Spring Security Authorization]
   │ Evaluates @PreAuthorize("hasAuthority('CUSTOMER_VIEW')") against tenant permissions
   ▼
[Service Layer & JPA Repository]
   │ Hibernate TenantFilter automatically injects 'WHERE organization_id = :currentTenant'
   ▼
[Response Finalization]
   │ Cleans up ThreadLocal context in finally block (prevents thread pool context leakage)
```

---

## 3. Mandatory Multi-Tenant Test Suite (Automated Matrix)

| Test Case | Scenario | Expected Result |
|---|---|---|
| `TC-MT-01` | Org A attempts `GET /customers/{cust_B_id}` | `404 Not Found` or `403 Forbidden` (Zero data leak) |
| `TC-MT-02` | Org A attempts `PUT /subscriptions/{sub_B_id}` with valid payload | `404 Not Found` (Zero mutation) |
| `TC-MT-03` | Org A attempts `POST /payments` referencing Invoice from Org B | `400 Bad Request / 404 Not Found` |
| `TC-MT-04` | Malicious payload injects `"organizationId": "target-uuid"` in `POST /customers` | Payload value discarded; entity saved strictly under authenticated tenant |
| `TC-MT-05` | User with revoked membership attempts API access | `403 Access Denied` |
