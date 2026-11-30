# Tech Stack

## Overview

Mieszkania is a full-stack rental/apartment management system: a Kotlin/Ktor REST API backend with a React/TypeScript SPA frontend, backed by PostgreSQL and secured via Keycloak. A native Android client (Kotlin/Jetpack Compose) consumes the same backend (debug build for the local stack, manually installed release APK for production).

## Backend

| Concern | Technology | Version |
|---|---|---|
| Language | Kotlin | 2.1.0 |
| Web framework | Ktor (Netty engine) | 3.0.1 |
| ORM | Exposed | 0.56.0 |
| Dependency injection | Koin | 4.1.0 |
| Database | PostgreSQL | 16.2 |
| Authentication | JWT via Keycloak (OIDC) | Keycloak 26.8.2 |
| Push sending | Firebase Admin SDK (FCM), enabled by `FCM_CREDENTIALS_PATH` | 9.12.0 |
| API docs | OpenAPI / Swagger (auto-generated from routing) | — |
| Build tool | Gradle (wrapper) | 8.14.4 |
| Testing | JUnit, MockK, Testcontainers | — |

**Rationale**: Kotlin + Ktor + Exposed gives a lightweight, coroutine-friendly REST stack without a heavyweight framework like Spring. Koin keeps DI simple and idiomatic to Kotlin. Keycloak centralizes auth/identity outside the app.

## Frontend

| Concern | Technology | Version |
|---|---|---|
| Language | TypeScript | 5.6.3 |
| Framework | React | 18.3.1 |
| Build tool | Vite | 8.0.7 |
| UI library | PrimeReact | 10.9.7 |
| Styling | Tailwind CSS | 3.4.19 |
| Server state | React Query | 5.96.2 |
| Routing | React Router | 7.14.0 |
| Auth | oidc-spa (no Redux; session state lives in oidc-spa) | 10.2.18 |
| Package manager | pnpm | — |
| Linting | ESLint (react-hooks, react-refresh plugins) | 9.39.4 |

**Rationale**: The frontend API client is generated directly from the backend's OpenAPI schema via openapi-generator-cli, keeping the two in sync without hand-written API bindings.

## Android (debug build and manual release APK)

Standalone Gradle build in `android/` (single `:app` module), independent of `backend/` and `frontend/`. Versions are pinned in `android/gradle/libs.versions.toml`; setup and runbook are in `android/README.md`.

| Concern | Technology | Version |
|---|---|---|
| Build | Android Gradle Plugin / Gradle (wrapper) | 9.5.1 / 9.9.1 |
| Language | Kotlin (KSP) | 2.4.21 (KSP 2.3.14) |
| SDK | compileSdk / targetSdk / minSdk | 37 / 36 / 26 |
| UI | Jetpack Compose (BOM), Material 3 | BOM 2026.09.00 |
| Navigation | Navigation 3 | 1.2.1 |
| Dependency injection | Hilt | 2.60.1 |
| HTTP client | Ktor Client (OkHttp engine, bearer Auth, kotlinx-serialization) | 3.6.1 |
| API client | openapi-generator (`kotlin`, library `multiplatform`) from the committed `android/openapi/openapi.json` | 7.27.0 |
| Auth | Hand-written Ktor Keycloak token client (password grant, refresh-token grant, logout); no AppAuth | — |
| Session storage | DataStore Preferences, encrypted with an Android Keystore AES-GCM key | DataStore 1.3.0 |
| Push | Firebase Cloud Messaging (BOM); google-services plugin applied only when `app/google-services.json` exists | BOM 35.2.0 / 4.4.4 |
| Testing | JUnit 4, kotlinx-coroutines-test, ktor-client-mock (JVM unit tests only) | 4.13.2 / 1.11.0 / 3.6.1 |

**Rationale**: The generated client keeps the app in sync with the backend's OpenAPI schema, as on the frontend. The in-app password login (Keycloak client `mieszkanie_android`, direct access grants on) is a debug-demo compromise; a production build should return to a browser-based Authorization Code + PKCE flow.

## Infrastructure

- **Containerization**: Docker (separate images for backend and frontend/nginx)
- **Local dev**: Docker Compose stack (`db/docker-compose.yaml`) provisioning PostgreSQL + Keycloak
- **Android**: debug APK installed via ADB; the emulator reaches the local stack through `adb reverse` (ports 8080, 8081); no release pipeline
- **Production**: `prod/` compose setup exists but is not yet fully configured
- **CI/CD**: none currently in place

## Known gaps

- No CI/CD pipeline configured yet
- Test coverage is integration-test-heavy (Testcontainers) with limited unit tests
- Production Docker Compose configuration is incomplete

*Generated from project analysis on 2026-08-04. Update as the stack evolves.*
