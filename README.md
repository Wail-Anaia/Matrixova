# Matrixova — Modern Operating Platform for Subscription-Based Organizations

> **Manage. Automate. Grow.**

Matrixova is a commercial-grade, multi-tenant SaaS platform built for organizations that operate using memberships, subscriptions, recurring payments, appointments, services, classes, and periodic plans.

---

## 🏛️ System Architecture

Matrixova is engineered as a **Modular Monolith** applying Clean Architecture and Domain-Driven Design (DDD) with clean hexagonal boundaries:

```text
Clients (Angular Web Standalone / Flutter Mobile Client)
   │ HTTPS / REST / JSON / JWT
   ▼
[Security & Tenant Context Gateway]
   │ Resolves TenantContext via JWT & User Memberships
   ▼
[Domain Modules]
   ├── Identity & Auth
   ├── Organization & Branches
   ├── User Memberships & RBAC
   ├── Customer CRM
   ├── Plans & Subscription State Machine
   ├── Invoicing, Payments & Gateway Abstraction
   ├── Auto-Renewal Engine & Retry Scheduler
   ├── Attendance & QR Check-in Terminal
   ├── Notification Dispatcher & Dynamic Templating
   └── Audit Logging & Platform SaaS Management
   │
   ▼
[PostgreSQL Database (Flyway Migrations) | Redis Cache]
```

---

## 🚀 Tech Stack

- **Backend**: Java 21 LTS, Spring Boot 3, Spring Security 6, Spring Data JPA, Hibernate, PostgreSQL, Flyway, Bean Validation, OpenAPI / Swagger.
- **Web Frontend**: Angular 18+ (Standalone Components, Signals, Reactive Forms, Obsidian Design System, Arabic RTL / English & French LTR).
- **Mobile App**: Flutter 3.22+ / Dart (Feature-First Clean Architecture, Adaptive Tablet/Phone Layouts, Camera QR Scanner, Secure Token Storage).
- **Database**: PostgreSQL 16 with deterministic versioned migrations.

---

## 📦 Directory Structure

```text
Matrixova/
├── backend/          # Spring Boot 3 (Java 21) REST API
├── web/              # Angular Standalone Web Application
├── mobile/           # Flutter Mobile & Tablet Application
├── infrastructure/   # Docker, CI/CD, and deployment configurations
├── docs/             # Master architectural and domain specifications
├── scripts/          # Local setup and environment helper scripts
├── docker-compose.yml# Local multi-service development environment
├── .env.example      # Environment variable template
└── README.md
```

---

## 🛠️ Quick Start

### 1. Configure Environment
Copy `.env.example` to `.env` and adjust configuration if needed:
```bash
cp .env.example .env
```

### 2. Start PostgreSQL via Docker (Optional)
```bash
docker-compose up -d postgres
```

### 3. Run Backend (Java 21)
```powershell
$env:JAVA_HOME = "C:\Program Files\Microsoft\jdk-21.0.12.8-hotspot"
$env:PATH = "$env:JAVA_HOME\bin;$env:PATH"
.\backend\mvnw.cmd spring-boot:run -f backend/pom.xml
```

### 4. Run Angular Web Application
```bash
cd web
npm install
npm run start
```

API documentation will be available at `http://localhost:8080/swagger-ui.html`.
Web interface will be available at `http://localhost:4200`.

---

## 📄 License
Commercial Proprietary — Matrixova SaaS. All rights reserved.
