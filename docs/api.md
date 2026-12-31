# Matrixova — REST API Specification & Endpoint Catalog

## 1. Protocol & Architectural Principles
- Base URL Prefix: `/api/v1`
- Content Type: `application/json; charset=utf-8`
- Authentication: `Authorization: Bearer <JWT_ACCESS_TOKEN>`
- Tenant Resolution Header (Optional for multi-org users, verified against token): `X-Organization-Id: <UUID>`
- Idempotency Header (Mandatory on financial/mutation requests): `Idempotency-Key: <UUID>`
- Traceability Header: `X-Request-Id: <UUID>`

---

## 2. Standardized Response & Error Contracts

### 2.1 Unified Success Envelope
```json
{
  "success": true,
  "data": {},
  "timestamp": "2026-08-18T10:00:00Z"
}
```

### 2.2 Standard Paginated Envelope
```json
{
  "success": true,
  "data": {
    "items": [],
    "page": 0,
    "size": 20,
    "totalElements": 154,
    "totalPages": 8,
    "hasNext": true,
    "hasPrevious": false
  },
  "timestamp": "2026-08-18T10:00:00Z"
}
```

### 2.3 Unified Error Envelope (RFC 7807 Compliant)
```json
{
  "timestamp": "2026-08-18T10:00:00Z",
  "status": 400,
  "code": "VALIDATION_ERROR",
  "message": "The request contains invalid parameters.",
  "errors": [
    {
      "field": "email",
      "rejectedValue": "invalid-email",
      "message": "Must be a valid email address format."
    }
  ],
  "traceId": "9b1deb4d-3b7d-4bad-9bdd-2b0d7b3dcb6d"
}
```

---

## 3. Comprehensive Endpoint Catalog

### 3.1 Authentication & User Session (`/api/v1/auth`)
| Method | Endpoint | Description | Auth Required | Permissions |
|---|---|---|---|---|
| `POST` | `/auth/register` | Register new user + initial organization | No | Public |
| `POST` | `/auth/login` | Authenticate with email/password (returns Access + Refresh tokens) | No | Public |
| `POST` | `/auth/refresh-token` | Exchange refresh token for new access token | No | Public |
| `POST` | `/auth/logout` | Revoke active refresh token | Yes | Authenticated |
| `POST` | `/auth/forgot-password`| Trigger password reset email flow | No | Public |
| `POST` | `/auth/reset-password` | Finalize password reset with secure token | No | Public |
| `GET`  | `/auth/me` | Return active user profile and organization memberships | Yes | Authenticated |

### 3.2 Organizations & Branches (`/api/v1/organizations`)
| Method | Endpoint | Description | Permissions |
|---|---|---|---|
| `GET`  | `/organizations/current` | Get active tenant profile & configuration | `SETTINGS_VIEW` |
| `PUT`  | `/organizations/current` | Update organization profile & branding | `SETTINGS_MANAGE` |
| `GET`  | `/organizations/current/branches` | List all branches for tenant | `BRANCH_VIEW` |
| `POST` | `/organizations/current/branches` | Create new branch | `BRANCH_MANAGE` |

### 3.3 Customer CRM (`/api/v1/customers`)
| Method | Endpoint | Description | Permissions |
|---|---|---|---|
| `GET`  | `/customers` | List customers (Dynamic search, status/branch filter, pagination) | `CUSTOMER_VIEW` |
| `POST` | `/customers` | Register new customer with concurrency-safe numbering & secure QR | `CUSTOMER_CREATE` |
| `GET`  | `/customers/{id}` | Get full customer profile | `CUSTOMER_VIEW` |
| `GET`  | `/customers/{id}/360` | Get Customer 360 view (profile, QR pass, timeline, summaries) | `CUSTOMER_VIEW` |
| `PUT`  | `/customers/{id}` | Update customer demographic and contact details | `CUSTOMER_UPDATE` |
| `PATCH`| `/customers/{id}/status` | Update customer lifecycle state (ACTIVE, INACTIVE, SUSPENDED, ARCHIVED) | `CUSTOMER_UPDATE` |
| `DELETE`| `/customers/{id}` | Soft-archive customer record | `CUSTOMER_DELETE` / `CUSTOMER_ARCHIVE` |
| `POST` | `/customers/{id}/qr/rotate` | Rotate and issue fresh opaque QR pass token | `CUSTOMER_UPDATE` / `CUSTOMER_QR_ROTATE` |
| `GET`  | `/customers/{id}/qr/status` | Retrieve active QR credential and validity status | `CUSTOMER_VIEW` |

### 3.4 Plans & Subscriptions (`/api/v1/plans`, `/api/v1/subscriptions`)
| Method | Endpoint | Description | Permissions |
|---|---|---|---|
| `GET`  | `/plans` | List active organization plans | `PLAN_VIEW` |
| `POST` | `/plans` | Create a new membership plan | `PLAN_MANAGE` |
| `PUT`  | `/plans/{id}` | Update plan details / pricing | `PLAN_MANAGE` |
| `GET`  | `/subscriptions` | Filter subscriptions by status, customer, plan | `SUBSCRIPTION_VIEW` |
| `POST` | `/subscriptions` | Create new subscription for a customer | `SUBSCRIPTION_CREATE` |
| `GET`  | `/subscriptions/{id}` | Subscription details + timeline history | `SUBSCRIPTION_VIEW` |
| `POST` | `/subscriptions/{id}/freeze` | Freeze subscription (dates, reason) | `SUBSCRIPTION_FREEZE` |
| `POST` | `/subscriptions/{id}/resume` | Resume frozen subscription early | `SUBSCRIPTION_FREEZE` |
| `POST` | `/subscriptions/{id}/cancel` | Cancel subscription | `SUBSCRIPTION_CANCEL` |
| `POST` | `/subscriptions/{id}/renew`  | Manually renew subscription | `SUBSCRIPTION_RENEW` |

### 3.5 Invoices & Payments (`/api/v1/invoices`, `/api/v1/payments`)
| Method | Endpoint | Description | Permissions |
|---|---|---|---|
| `GET`  | `/invoices` | List and search invoices (status, dates, customer, query, pagination) | `INVOICE_VIEW` |
| `POST` | `/invoices` | Create a new manual invoice with line items, tax, and discount | `INVOICE_CREATE` |
| `GET`  | `/invoices/{id}` | Get detailed invoice with line items and financial breakdown | `INVOICE_VIEW` |
| `POST` | `/invoices/{id}/void` | Void an unpaid invoice | `INVOICE_VOID` |
| `GET`  | `/payments` | List and search payments (status, method, customer, invoice, query) | `PAYMENT_VIEW` |
| `POST` | `/payments` | Process and record payment against invoice with idempotency enforcement | `PAYMENT_CREATE` |
| `GET`  | `/payments/{id}` | Get payment details and attempt log | `PAYMENT_VIEW` |
| `GET`  | `/payments/invoice/{invoiceId}` | Get all payments recorded for a specific invoice | `PAYMENT_VIEW` |

### 3.6 Automated Billing & Dunning (`/api/v1/billing/automation`)
| Method | Endpoint | Description | Permissions |
|---|---|---|---|
| `POST` | `/billing/automation/run` | Trigger immediate automated billing run across due subscriptions | `INVOICE_CREATE` / `ORGANIZATION_OWNER` |
| `GET`  | `/billing/automation/runs` | List audit history of automated billing batch runs | `INVOICE_VIEW` |
| `GET`  | `/billing/automation/dunning` | List active and historical dunning recovery cases | `INVOICE_VIEW` |
| `POST` | `/billing/automation/dunning/{id}/retry` | Manually trigger a payment retry for a dunning case | `PAYMENT_CREATE` |

### 3.7 Attendance & QR Check-in (`/api/v1/attendance`)
| Method | Endpoint | Description | Permissions |
|---|---|---|---|
| `POST` | `/attendance/check-in/qr` | Fast check-in via opaque QR token (`qrToken`, `branchId`) | `ATTENDANCE_CHECKIN` |
| `POST` | `/attendance/check-in/manual` | Manual check-in by staff (`customerId`, `branchId`) | `ATTENDANCE_CHECKIN` |
| `POST` | `/attendance/{id}/check-out` | Record checkout time by attendance ID | `ATTENDANCE_CHECKIN` |
| `POST` | `/attendance/check-out/qr` | Record checkout time using member `qrToken` query param | `ATTENDANCE_CHECKIN` |
| `GET`  | `/attendance/live` | Live on-premises open attendee list (optional `branchId` filter) | `ATTENDANCE_VIEW` |
| `GET`  | `/attendance/occupancy/{branchId}` | Real-time branch occupancy count, capacity, and load percentage | `ATTENDANCE_VIEW` |
| `GET`  | `/attendance/history` | Dynamic search across attendance records (`customerId`, `branchId`, `status`, `method`, `fromTime`, `toTime`, pagination) | `ATTENDANCE_VIEW` |

### 3.8 Webhooks (`/api/v1/webhooks`)
| Method | Endpoint | Description | Auth Type |
|---|---|---|---|
| `POST` | `/webhooks/stripe` | Stripe signature-verified payment webhook | HMAC Signature |

