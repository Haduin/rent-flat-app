# Architecture

## System shape

Mieszkania is one REST backend with two clients:

- **Backend** (`backend/`): Kotlin/Ktor REST API, feature-modularized, backed by PostgreSQL via Exposed.
- **Frontend** (`frontend/`): React/TypeScript SPA consuming the backend through a generated OpenAPI client.
- **Android** (`android/`): native Kotlin/Jetpack Compose client, a client with web v2 parity (debug build for the local stack, manually installed release APK for production) (Dashboard, Mieszkania, Osoby, Szablony, Koszty, Wpłaty, Kontrakty and their actions) consuming the same backend through a generated OpenAPI client.

Backend and frontend are independently containerized; all clients talk to the backend over HTTP. Authentication is delegated to a shared Keycloak instance (OIDC/JWT), and every client presents tokens with the same issuer (`http://localhost:8081/realms/mieszkanie_realm` locally).

## Backend architecture

The backend is organized by business feature rather than by technical layer at the top level. Each feature module lives under `pl.chodan.model.<feature>` and internally splits into the same four sublayers:

```
model/
  apartment/
    database/   — Exposed Table objects (entities)
    dto/        — @Serializable data transfer objects
    service/    — business logic
    routing/    — Ktor routes + OpenAPI annotations
  contract/
  expenses/
  notifications/  (device registry, push sender and dispatcher)
  payments/
  persons/   (package currently spelled "perons" — known typo)
  room/
```

Request flow: **Routing → Service → Database**. Routing handlers parse/validate input and delegate to services; services contain business logic and talk to Exposed table objects; Exposed maps directly onto PostgreSQL tables.

Cross-cutting concerns live outside the feature modules:
- `Application.kt` — entry point, wires routing
- `Module.kt` — authentication (JWT/Keycloak), CORS, content negotiation/serialization, OpenAPI setup
- `database/DatabaseProvider.kt` — connection/session management via Exposed
- Koin `AppModule` — dependency injection wiring across services/repositories

**Push notifications** (`model/notifications`): clients register FCM tokens with `POST`/`DELETE /devices` (table `flat.push_device`). After the transaction that marks a payment PAID returns, `PaymentService` publishes `PaymentConfirmed` to `NotificationDispatcher`, which asynchronously sends a data-only message to every device not owned by the actor (JWT `sub`) and prunes invalid tokens. `PushSender` is `FcmPushSender` (firebase-admin) when `FCM_CREDENTIALS_PATH` is set, otherwise `LoggingPushSender`. Delivery is best effort (no outbox or retries).

**Migration in progress**: the codebase is mid-refactor (branch `dodawania-kosztow`) from a flat structure (`database/`, `routing/`, `services/`, a shared `Dto.kt`) to the feature-module layout described above. Apartment and Contract modules have already been migrated; Expenses/Payments/Room are following the same pattern.

## Frontend architecture

Component-based SPA structure:

- `src/pages/<feature>/` — feature pages, mirroring backend feature boundaries (apartments, contracts, persons, payments, expenses)
- Shared components (modal, checkbox, select, date-selector, text-field, confirmation-dialog, payment-status-tag, etc.) — each in its own directory
- Generated API client (via `openapi-generator-cli` against the backend's OpenAPI schema) — kept in sync with backend contracts rather than hand-maintained
- React Query for server-state caching/fetching; no Redux
- oidc-spa (`src/oidc.tsx`) for Keycloak-based auth: it owns the session and tokens, and the router enforces login on protected routes

## Android architecture

Standalone Gradle build (`android/`, single `:app` module, package `pl.chodan.mieszkania`), split by feature:

```
auth/         — AuthRepository, Keycloak token client, encrypted session store
login/        — login screen + ViewModel
navigation/   — Navigation 3 root (login ↔ shell) driven by the session state
shell/        — app shell: bottom bar, "Więcej" sheet, shared month, per-tab Nav3 stacks (TabsState reducer)
dashboard/    — monthly statistics per apartment
apartments/   — list → detail, apartment/room forms
persons/      — tenants list and forms
templates/    — cost templates
expenses/     — monthly costs (generate, add, confirm, edit, delete)
payments/     — monthly payments (confirm, split, edit)
contracts/    — contracts, forms and change history
push/         — FCM messaging service, token registrar, display gate, notification text, pending deep link
network/      — Ktor HttpClient (bearer Auth), apiCall/ApiResult + ServerError(code, details) mapping
ui/           — theme, components kit, form kit (validators/field state), formatting (pl-PL), screen/form state helpers
```

- The API client is generated at build time by openapi-generator (`kotlin`, library `multiplatform`) from the committed snapshot `android/openapi/openapi.json` and is never edited by hand.
- Hilt wires the graph; ViewModels call the generated API through `apiCall`, which maps responses to `ApiResult` (backend `ApiError` messages or app copy).
- Auth is an in-app password login: a Ktor token client calls Keycloak directly (`grant_type=password` as public client `mieszkanie_android`, `grant_type=refresh_token`, `POST .../logout`). Tokens are stored in DataStore, encrypted with an Android Keystore AES-GCM key, and the Ktor bearer plugin attaches and refreshes them. This is a debug-demo compromise (the app sees the password; no browser SSO or 2FA); a production build should return to a browser-based Authorization Code + PKCE flow.
- Push (optional): FCM data messages are formatted on the device and shown only with a live session; a tap opens Wpłaty on the payment's month. The google-services plugin is applied, and push enabled (`BuildConfig.PUSH_ENABLED`), only when the gitignored `app/google-services.json` exists.
- Debug build: cleartext is allowed only for `localhost` in `src/debug`, and the emulator reaches the local backend and Keycloak through `adb reverse` so the token issuer matches the one the backend expects.

## Data flow

1. User authenticates against Keycloak; the frontend holds the resulting JWT via oidc-spa, the Android app via its encrypted token store.
2. The client calls backend REST endpoints with the JWT attached; Ktor validates it against Keycloak's JWKS.
3. Routing layer delegates to the relevant feature's service, which reads/writes PostgreSQL via Exposed.
4. Responses are serialized DTOs, matching the OpenAPI schema the frontend and Android clients were generated from.

## Known architectural gaps

- No architecture decision records (ADRs) — the flat-to-feature-module migration has no documented rationale trail.
- No CI/CD — architecture changes aren't currently verified by automated pipelines.
- Test coverage skews toward integration tests (Testcontainers); unit-level coverage of service logic is thin.

*Generated from project analysis on 2026-08-04. Update as the refactor completes and new modules are added.*
