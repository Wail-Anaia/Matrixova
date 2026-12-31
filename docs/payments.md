# Matrixova — Payments, Invoicing & Gateway Abstraction

## 1. Architectural Independence & Provider Abstraction

Financial transactions must never be hard-coupled to any single payment gateway (e.g. Stripe, Adyen, CMI, Paymob). Matrixova defines a vendor-agnostic payment abstraction:

```text
┌─────────────────────────────────────────────────────────────┐
│                     PaymentService                          │
└──────────────────────────────┬──────────────────────────────┘
                               │
                ┌──────────────┴──────────────┐
                ▼                             ▼
   ┌──────────────────────────┐  ┌──────────────────────────┐
   │  ManualPaymentProviders  │  │   GatewayPaymentAdapter  │
   │  • CashPaymentProvider   │  │   • StripePaymentProvider│
   │  • BankTransferPayment   │  │   • Webhook Processing   │
   │  • ManualCardPayment     │  │   • Tokenized Cards      │
   └──────────────────────────┘  └─────────────┬────────────┘
                                               │
                                ┌──────────────┴──────────────┐
                                ▼                             ▼
                    ┌──────────────────────┐      ┌──────────────────────┐
                    │ StripePaymentProvider│      │ FutureGatewayAdapter │
                    └──────────────────────┘      └──────────────────────┘
```

### 1.1 Provider Interface & Registry
- `PaymentProvider` interface defines:
  - `String getProviderName()`
  - `boolean supports(PaymentMethod paymentMethod)`
  - `PaymentExecutionResult processPayment(PaymentExecutionRequest request)`
  - `RefundExecutionResult processRefund(RefundExecutionRequest request)`
- `PaymentProviderRegistry` dynamically routes requests to the appropriate implementation based on the `PaymentMethod` (e.g. `CASH`, `CREDIT_CARD`, `DEBIT_CARD`, `BANK_TRANSFER`, `STRIPE`).

---

## 2. Invoicing & Financial Immutability
- **Sequential Numbering**: Concurrency-safe, tenant-scoped invoice numbering (`INV-000001`, `INV-000002`) generated via `SequenceGeneratorService` using pessimistic row-locking on `organization_sequences`.
- **Financial Precision**: All amounts (`subtotal`, `taxAmount`, `discountAmount`, `totalAmount`, `paidAmount`, `remainingBalance`) strictly use `BigDecimal` with 2 decimal places (`RoundingMode.HALF_UP`).
- **Status Lifecycle**:
  - `ISSUED`: Created and open for payment.
  - `PARTIALLY_PAID`: Received partial payment; balance due remaining.
  - `PAID`: Fully settled (`paidAmount >= totalAmount`).
  - `OVERDUE`: Past `dueDate` without full settlement.
  - `VOID`: Cancelled prior to payment.

---

## 3. Payments & Idempotency Architecture
- **Multiple Attempts per Invoice**: `Payment` (completed payment record) and `PaymentAttempt` (gateway transaction attempt log) are decoupled.
- **Idempotency Key Enforcement**:
  - Every payment request mandates a unique `idempotencyKey` stored on `payment_attempts(idempotency_key)`.
  - In case of duplicate client requests or network retries, the system detects the existing attempt, verifies the completed payment, and returns the existing `PaymentDto` without duplicate billing.
- **Partial Payments**:
  - Invoices support multiple partial payments over time.
  - Each payment records its own sequential payment number (`PAY-000001`, `PAY-000002`) and updates the invoice's `paidAmount` and remaining balance.

---

## 4. Multi-Tenant Security & RBAC
- Strict server-side scoping on every query and mutation via `SecurityUtils.getRequiredTenantId()`.
- Granular permissions:
  - `INVOICE_VIEW`: Read and filter invoices.
  - `INVOICE_CREATE`: Create manual or subscription invoices.
  - `INVOICE_VOID`: Void unpaid invoices.
  - `PAYMENT_VIEW`: View payment history.
  - `PAYMENT_CREATE`: Settle and record payments against invoices.
