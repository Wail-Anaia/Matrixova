# Matrixova — Notification Engine & Communications

## 1. Multi-Channel Notification Pipeline
Matrixova routes all outbound communications through an asynchronous, event-driven dispatcher:

```text
[Domain Event (e.g. SubscriptionExpiringEvent)]
   │
   ▼
[NotificationEventListener (@Async)]
   │ 1. Reads Organization Notification Preferences & Customer Channel Opt-ins
   │ 2. Fetches Organization-customized or Default Template
   │ 3. Interpolates Parameters (e.g. {{customer_name}}, {{days_remaining}})
   ▼
[Channel Dispatcher]
   ├── Email Channel (SMTP / SendGrid / SES)
   ├── Push Channel (Firebase Cloud Messaging - FCM)
   ├── SMS Channel (Twilio / Local SMS Gateway)
   └── WhatsApp Channel (Future Meta Cloud API)
   │
   ▼
[Persist Audit Record in `notifications` table (Status: SENT, FAILED)]
```

---

## 2. Supported System Events & Triggers
1. `SUBSCRIPTION_CREATED`: Welcome email + digital member pass QR code.
2. `SUBSCRIPTION_EXPIRING`: Automated renewal reminder (Sent at D-7, D-3, D-1 according to org settings).
3. `SUBSCRIPTION_EXPIRED`: Immediate notification with renewal link.
4. `PAYMENT_SUCCESS`: Electronic invoice & receipt PDF attachment.
5. `PAYMENT_FAILED`: Alert with instructions to update payment method.
6. `RENEWAL_FAILED`: Urgent warning regarding grace period and upcoming suspension.
7. `PASSWORD_RESET` & `EMAIL_VERIFICATION`: High-priority transactional security emails.
