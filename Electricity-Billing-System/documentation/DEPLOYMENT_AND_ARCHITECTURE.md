# Electricity Billing Management System V3.0 — Architecture & Deployment Guide

## 1. Multi-Platform Architecture
- **`shared-core/`**: Java 17+ models, `BillingEngine` (progressive slab calculations), `ValidationUtils`, `DateUtils`, `FormatUtils`.
- **`backend/`**: Spring Boot 3.4.1 REST API, Spring Security (BCrypt + HMAC-SHA256 JWT tokens + RBAC `ADMIN`/`STAFF`/`CUSTOMER`), JPA/Hibernate, PostgreSQL (`schema-postgres.sql`), OpenAPI/Swagger (`/swagger-ui.html`).
- **`desktop-app/`**: JavaFX 21 Windows desktop application with Graphite Luxe CSS, offline SQLite + sync queue, Apache PDFBox export, and CSV export.
- **`android-app/`**: Native Java Android Studio project (Material 3, Graphite Luxe colors, `EbmsSqliteHelper` offline storage, `MobileApiClient` HTTPS/JSON sync, `SplashActivity`, `LoginActivity`, `MainActivity`, `ModuleHostFragment`).

## 2. Production Deployment

### Backend (Spring Boot + PostgreSQL)
1. Provision PostgreSQL and run `backend/src/main/resources/schema-postgres.sql`.
2. Set environment variables (never hardcode production secrets):
   - `DB_URL=jdbc:postgresql://<host>:5432/ebms_v3`
   - `DB_USERNAME=<db_user>`
   - `DB_PASSWORD=<db_password>`
   - `EBMS_JWT_SECRET=<at-least-32-char-random-secret>`
   - `SSL_ENABLED=true`, `SSL_KEYSTORE_PATH=<path.p12>`, `SSL_KEYSTORE_PASSWORD=<pass>`
3. Build and run:
   ```bash
   mvn clean package -pl shared-core,backend -am -DskipTests
   java -jar backend/target/backend-3.0.0.jar --spring.profiles.active=prod
   ```

### Windows Desktop (JavaFX + jpackage)
1. Build the desktop JAR and bundle a Windows installer with JDK `jpackage`:
   ```powershell
   mvn clean package -pl shared-core,desktop-app -am -DskipTests
   jpackage --input desktop-app/target --name "EBMS-V3" --main-jar desktop-app-3.0.0.jar --main-class com.student.electricity.desktop.DesktopLauncher --type exe
   ```

### Android (Signed APK / AAB)
1. Open `Electricity-Billing-System/android-app` in **Android Studio**.
2. Configure your release keystore in `Build > Generate Signed Bundle / APK` to produce a signed `.apk` or `.aab`.
