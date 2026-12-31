# Matrixova — Design System & Angular Frontend Architecture

## 1. Visual Philosophy & Design Identity
Matrixova's aesthetic is engineered to convey **Trust, Precision, Intelligence, and Control**, inspired by best-in-class international tools (Linear, Stripe, Vercel, Notion) without copying them.

### Key Visual Attributes:
- **Clean Obsidian & Slate Palette**: Dark mode foundation (`#090d16` canvas, `#111827` surface cards) with crisp contrast (`#f8fafc` text) and elegant light mode alternate.
- **Vibrant Accent Tokens**:
  - Brand Indigo: `#6366f1` / Hover `#4f46e5`
  - Success Emerald: `#10b981`
  - Warning Amber: `#f59e0b`
  - Danger Rose: `#ef4444`
  - Sky Cyan: `#0ea5e9`
- **Typography**: Inter / Outfit modern sans-serif with monospace tabular numerals for metrics, currency, and invoice tables (`font-variant-numeric: tabular-nums`).
- **Surface Elevation**: Micro-borders (`border: 1px solid rgba(255, 255, 255, 0.08)` in dark mode) paired with subtle depth shadows instead of muddy heavy drop shadows.

---

## 2. Angular Architecture & Component Hierarchy

Matrixova Web is built using modern **Angular Standalone Components** with `inject()` dependency injection, reactive signals, and explicit route-based code splitting.

```text
web/src/app/
├── core/
│   ├── auth/           # AuthService, TokenStorage, AuthGuard, RoleGuard
│   ├── interceptors/   # JwtInterceptor, TenantInterceptor, ErrorInterceptor
│   ├── i18n/           # TranslationLoader, DirectionalityService (RTL/LTR)
│   └── models/         # User, Organization, Customer, Subscription, ApiResponse
├── shared/
│   ├── ui/             # Design System Components (Button, Card, Modal, Badge, Table, Input)
│   ├── pipes/          # CurrencyPipe, DateFormatPipe, SafeHtmlPipe
│   └── directives/     # HasPermissionDirective, ClickOutsideDirective
└── features/
    ├── auth/           # Login, Register, ForgotPassword
    ├── dashboard/      # KPI cards, Revenue trends, Expiration alerts, Live occupancy
    ├── customers/      # Directory, 360 Customer Profile, Pass generator
    ├── subscriptions/  # Subscriptions list, Plan picker, Freeze modal, History
    ├── payments/       # Invoices list, Payment collector, Receipt viewer
    ├── attendance/     # Fast Check-in Console, QR scanner terminal, Daily log
    └── settings/       # Organization details, Branches, Staff roles, Templates
```

---

## 3. Internationalization (i18n) & RTL/LTR Strategy
- **Supported Locales**: English (`en`), French (`fr`), Arabic (`ar`).
- **Dynamic Directionality**: The root `<html>` element dynamically binds `dir="rtl"` or `dir="ltr"` and `lang="ar|en|fr"` when switching languages.
- **CSS Logical Properties**: All layouts utilize logical properties (`margin-inline-start`, `padding-inline-end`, `inset-inline-start`) instead of hardcoded `left`/`right`, ensuring natural bidirectional rendering without broken layouts.
