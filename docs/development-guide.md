# Matrixova — Developer Setup & Operational Guide

## 1. Local Prerequisites & Verified Toolchain

### Exact Baseline Toolchain (2026 Production Standard):
- **Java**: **Java 21 LTS** (Installed at `C:\Program Files\Microsoft\jdk-21.0.12.8-hotspot`)
- **Backend Framework**: **Spring Boot 3.3.x / 3.4.x** (Current stable release compatible with Java 21 LTS & Spring Security 6)
- **Build Tool**: **Maven 3.9+** with included reproducible Maven Wrapper (`mvnw` / `mvnw.cmd`)
- **Node.js**: **Node.js v24.14.0** with **npm 11.9.0**
- **Web Framework**: **Angular 18+ / 19+** (Standalone Components, Signals, Reactive Forms)
- **Mobile Framework**: **Flutter 3.22+ / Dart 3.4+** (Clean Architecture, Android/iOS)
- **Database**: **PostgreSQL 16** (with Flyway versioned migrations)

---

## 2. Environment Variables Configuration

Copy `.env.example` to `.env` (or configure your shell environment variables):

```bash
# Matrixova Core Server Configuration
PORT=8080
SPRING_PROFILES_ACTIVE=dev

# PostgreSQL Configuration
DB_HOST=localhost
DB_PORT=5432
DB_NAME=matrixova_db
DB_USER=matrixova_admin
DB_PASSWORD=matrixova_dev_secret_change_in_prod

# JWT Security Secrets (Minimum 256-bit cryptographically secure secret)
JWT_SECRET=404E635266556A586E3272357538782F413F4428472B4B6250645367566B5970
JWT_EXPIRATION_MINUTES=15
JWT_REFRESH_EXPIRATION_DAYS=30

# CORS Allowed Origins
CORS_ALLOWED_ORIGINS=http://localhost:4200,http://localhost:3000
```

---

## 3. How to Run Backend

Set the Java 21 environment and use the Maven Wrapper:

```powershell
# PowerShell
$env:JAVA_HOME = "C:\Program Files\Microsoft\jdk-21.0.12.8-hotspot"
$env:PATH = "$env:JAVA_HOME\bin;$env:PATH"

# Run tests
.\backend\mvnw.cmd test -f backend/pom.xml

# Start Spring Boot in dev profile
.\backend\mvnw.cmd spring-boot:run -f backend/pom.xml
```

---

## 4. How to Run Angular Web

```bash
cd web
npm install
npm run start # Serves at http://localhost:4200 with API proxy to http://localhost:8080
```

---

## 5. How to Run Flutter Mobile

```bash
cd mobile
flutter pub get
flutter analyze
flutter test
flutter run
```

---

## 6. Docker Development Environment

If Docker is available on your workstation:
```bash
# Launch PostgreSQL container
docker-compose up -d postgres
```
