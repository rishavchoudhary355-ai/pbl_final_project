# AquaSense City - architecture (through Phase 4)

```
 Browser (HTML / CSS / JS, OpenStreetMap embed, Chart.js)
        |  JSON over HTTP, session cookie (Phase 4)
        v
 Spring Boot  :8080   <- serves the frontend files AND the /api/** endpoints
   |  Spring Security   login, roles, ownership checks
   |  Spring Data JPA   -> MySQL :3306   (schema owned by Flyway)
   |  MlClient          -> Python FastAPI :8000   (X-ML-API-Key header)
```

| Part | Technology | Folder | Responsible for |
|---|---|---|---|
| Frontend | HTML, CSS, JS | `backend/src/main/resources/static/` | UI. Water-demand form calls the signed-in Spring API; dashboard, map and flood widgets remain sample/demo features. |
| Main backend | Java 17, Spring Boot 3.3 | `backend/` | Users, profiles, auth, reports, alerts, water points, dashboard data, admin, all `/api/**` |
| Database | MySQL 8, Flyway | `backend/src/main/resources/db/migration/` | Persistent data. Hibernate only *validates*, Flyway *creates* tables |
| ML service | Python 3.10+, FastAPI, pandas, NumPy, scikit-learn | `ml-service/` | Demand model training/evaluation/inference, flood image classification |

## Rules that keep it understandable
1. The browser talks **only** to Spring Boot. Only Spring Boot talks to Python.
2. Python never touches the database. Spring Boot sends it the data to train on and stores what it returns.
3. All schema changes are new Flyway files (`V2__...sql`). Never edit an applied migration.
4. Every data row carries a `data_origin` label and a `source_id`, so demo data can never pass as real data.
5. Secrets live in `.env` (git-ignored). `.env.example` shows the keys.

## Database (V1): 18 tables
Reference: `cities`, `data_sources`, `localities`, `geo_boundaries` | Users: `users`, `user_profiles`, `saved_locations` | Measurements: `water_records` (demand + supply), `weather_records` (rain + temperature), `water_points`, `flood_risk_assessments` | ML/uploads: `image_uploads`, `ml_models`, `ml_predictions` | Citizen workflow: `citizen_reports`, `report_status_history`, `alerts`, `alert_status_history`.

Choices worth knowing: demand and supply share one table because they are paired per locality per day; roles are `CITIZEN` and `ADMIN`; alerts have an `alert_kind` (`OFFICIAL`, `SYSTEM_GENERATED`, `CITIZEN_REPORT`, `DEMO`) so the UI can never present a citizen report as an official warning.

## Security baseline in this phase
Only the frontend files and `/api/health` are public. Every other `/api/**` URL returns 401, because no login exists yet. The default Spring "random password" user is disabled. Real authentication arrives in Phase 4.

## Java data layer (Phase 3)
* `com.aquasense.domain` - 18 entities, one per table (`BaseEntity` gives the `id`; `UserProfile` uses the user's id as its own primary key). Relationships are `@ManyToOne(fetch = LAZY)` with no cascade, matching the database `ON DELETE` rules. `DataSourceInfo` is the entity for the `data_sources` table.
* `com.aquasense.domain.enums` - 13 enums that mirror the SQL `CHECK` lists. Enum columns are forced to `VARCHAR` (`@JdbcTypeCode`) because Hibernate 6 would otherwise expect a native MySQL `ENUM`.
* `com.aquasense.repository` - 18 Spring Data repositories. Lookups that return private data take the owner id (for example `findByPublicIdAndUserId`) so Phase 4 services can enforce "users only see their own data" in the query itself.
* Timestamps (`created_at`, `updated_at`, ...) are set by the entities in UTC, not by MySQL defaults, so they are consistent whatever time zone your MySQL server uses. The connection also forces UTC.
* Entities validate themselves (`@NotBlank`, `@Size`, `@DecimalMin`...) before saving, and the database `CHECK` constraints are a second safety net.

## Authentication (Phase 4)
* **Sessions, not tokens.** Spring Security keeps the login in a server-side session; the browser holds only an opaque HttpOnly cookie. Cookie settings are in `application.yml` (`server.servlet.session`).
* **CSRF.** A readable `XSRF-TOKEN` cookie is copied by `api.js` into the `X-XSRF-TOKEN` header on every write. Missing or wrong token = 403.
* **Passwords.** `PasswordPolicy` checks strength; `BCryptPasswordEncoder` (strength 12) hashes. Wrong passwords are counted; 5 in a row lock the account for 15 minutes (`LoginAttemptService`).
* **Roles.** `CITIZEN` and `ADMIN` (the `users.role` column). `/api/admin/**` needs ADMIN twice over: a URL rule in `SecurityConfig` and `@PreAuthorize` on the controller. Public registration always creates a CITIZEN; the first ADMIN comes from `.env` (`AdminBootstrapRunner`) or a manual SQL update.
* **Ownership.** `/api/me/**` takes the user id from the session only. `/api/users/{id}/profile` allows only the owner or an ADMIN.
* **Session revalidation.** `SessionRevalidationFilter` checks the database on each `/api` call: a disabled user, a changed role or a changed password ends old sessions immediately.
* **Errors.** `GlobalExceptionHandler` and `JsonErrorWriter` produce one JSON error shape (see `docs/api-auth.md`).
* **Migration V2** adds `failed_login_count`, `locked_until`, `password_changed_at` and two indexes. V1 is untouched.

## What is intentionally NOT done yet
`GET /api/localities` serves the seeded reference rows (V3). There are no REST controllers or services for reports, alerts management, water points and dashboard data (next integration phase), the frontend still uses its built-in sample data (Phase 5), only locality seed data, and no committed trained model (you train it locally).
