# Matrixova — Security Architecture & Threat Mitigation

## 1. Threat Matrix & Defense Strategy

| Threat Category | Primary Risk | Matrixova Architectural Mitigation |
|---|---|---|
| **Cross-Tenant Data Leakage** | Tenant A accesses Tenant B records via forged IDs | Context-driven tenant resolution (`TenantContextFilter`), base entity tenant assignment, Hibernate `@Filter` enforcement, and service-level ownership validation. |
| **Broken Object Level Auth (IDOR)** | User modifies UUID in request to access unauthorized record | All queries must include `WHERE organization_id = :tenantId AND id = :id`. Controllers never accept raw `organizationId` from client body. |
| **Authentication & Token Theft** | JWT replay or stolen tokens | Short-lived access tokens (15 mins) + rotated refresh tokens stored with SHA-256 hash in DB with device fingerprinting and family revocation. |
| **Credential Attacks & Brute Force** | Dictionary and credential stuffing | BCrypt (work factor 12) or Argon2id + IP and email-based rate limiting via Bucket4j / Redis token bucket. |
| **Mass Assignment** | Malicious fields injected in JSON | Strict DTOs for all mutations; JPA entities are never exposed in REST controllers. |
| **Financial Replay & Double Charges**| Duplicate payments triggered by retries or double clicks | Mandatory `Idempotency-Key` validated in `PaymentAttemptService` with unique database constraint. |
| **Sensitive Data Exposure** | Card numbers / tokens exposed in logs | PII masking filters in Logback; no raw card data ever touches the Matrixova database or logs. |

---

## 2. JWT & Token Lifecycle Specification
1. **Access Token**:
   - Format: Signed JWT (HMAC-SHA256 or RSA-256)
   - Lifetime: 15 minutes
   - Payload Claims:
     - `sub`: User UUID
     - `email`: User email
     - `org_id`: Active Organization UUID
     - `roles`: `["ORGANIZATION_ADMIN"]`
     - `permissions`: `["CUSTOMER_VIEW", "SUBSCRIPTION_CREATE", ...]`
2. **Refresh Token**:
   - Format: Secure random 64-byte cryptographic token
   - Lifetime: 30 days
   - Stored in Database: `token_hash = SHA-256(raw_token)`
   - Revocation: When rotated, the old token is marked revoked. If a revoked token is used, all tokens in the family are instantly revoked (Breach detection).

---

## 3. PostgreSQL Row-Level Security (RLS) Evaluation & Decision

### Evaluation:
- **Pros**: Database-level guarantee that even a raw SQL query cannot return rows belonging to another tenant.
- **Cons & Operational Complexity in JPA/Spring Boot**:
  - Connection pooling (HikariCP): Connections are reused across different requests and tenants.
  - Executing `SET LOCAL app.current_tenant_id = '...'` before every transaction requires custom connection interceptors.
  - High risk of context leakage across pooled threads if connection reset fails on error.
  - Increased query overhead on high-throughput OLTP check-ins.

### Architectural Decision:
- **Primary Isolation (Application & ORM Layer)**:
  - Spring Security + `ThreadLocal` `TenantContext`.
  - JPA `@EntityListeners` + Hibernate `@FilterDef(name = "tenantFilter", parameters = @ParamDef(name = "organizationId", type = UUID.class))` automatically applied to all session queries.
  - Base Repository interface (`TenantAwareRepository`) overriding standard `findById`, `findAll`, etc., to always enforce `organizationId`.
- **Database Hardening**:
  - Composite unique constraints on `(organization_id, ...)`.
  - Automated integration test suite executing 100+ cross-tenant violation assertions.
