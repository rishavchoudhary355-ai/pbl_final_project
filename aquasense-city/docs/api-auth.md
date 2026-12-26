# Authentication and user API (Phase 4)

All endpoints are on the Spring Boot server (default `http://localhost:8080`), JSON in and out.
Errors always look like: `{"status": 400, "detail": "Friendly text", "code": "STABLE_CODE", "errors": ["field: problem", ...]}`.

## How a browser talks to it
1. `GET /api/auth/csrf` sets an `XSRF-TOKEN` cookie (readable by JavaScript; it is a CSRF token, not a login).
2. Every `POST/PUT/PATCH/DELETE` must send that value in the header `X-XSRF-TOKEN`. Without it the server answers `403 CSRF_INVALID`. `static/js/api.js` does this automatically.
3. `POST /api/auth/login` sets the session cookie `AQUASENSE_SESSION` (HttpOnly, SameSite=Lax, Secure when `SESSION_COOKIE_SECURE=true`). The cookie is sent automatically; JavaScript never sees it.
4. Idle sessions expire after 30 minutes.

## Endpoints
| Method and path | Who | What | Success | Typical errors |
|---|---|---|---|---|
| `GET /api/health` | anyone | database + ML service status | 200 | 503 if the database is down |
| `GET /api/auth/csrf` | anyone | makes sure the CSRF cookie exists | 204 | |
| `POST /api/auth/register` | anyone | create a CITIZEN account. Body: `displayName`, `email`, `password` (+ optional `preferredLocalityId`). A `role` field is ignored | 201 `{id,email,displayName,role}` | 400 `VALIDATION_ERROR` (weak password, bad email), 409 `EMAIL_ALREADY_REGISTERED`, 403 `CSRF_INVALID` |
| `POST /api/auth/login` | anyone | body `email`, `password`; starts a session | 200 `{id,email,displayName,role}` | 401 `INVALID_CREDENTIALS` (same text for unknown email and wrong password), 423 `ACCOUNT_LOCKED` (5 wrong passwords = 15 minute lock) |
| `POST /api/auth/logout` | signed in | ends the session | 204 | |
| `GET /api/auth/me` | signed in | who am I | 200 | 401 `UNAUTHENTICATED` |
| `GET /api/me` | signed in | my profile | 200 | 401 |
| `PUT /api/me/profile` | signed in | change `displayName`, `bio`, `preferredLocalityId`, `alertEmailEnabled`, `alertMinSeverity`. Email and role cannot be changed here | 200 profile | 400 `VALIDATION_ERROR` |
| `POST /api/me/password` | signed in | body `currentPassword`, `newPassword`; other sessions are ended | 204 | 400 `CURRENT_PASSWORD_INCORRECT`, 400 `VALIDATION_ERROR` |
| `GET /api/me/reports` | signed in | my own reports (the user id comes from the session, never from the request) | 200 list | |
| `GET /api/me/alerts` | signed in | alerts linked to my reports, plus alerts for my preferred locality at or above my minimum severity | 200 list | |
| `GET /api/users/{id}/profile` | owner or ADMIN | profile by id | 200 | 403 `FORBIDDEN` for any other user |
| `GET /api/admin/users?page=0&size=50` | ADMIN | list users (no password hashes) | 200 list | 401, 403 |
| `PATCH /api/admin/users/{id}/enabled` | ADMIN | body `{"enabled": true/false}`; disabling ends that user's sessions | 200 | 400 `CANNOT_DISABLE_SELF`, 404 |

Any other `/api/**` URL requires a signed-in user (401 otherwise). There is no endpoint that creates or promotes an administrator.

## Password rules
At least 10 characters, a lowercase letter, an uppercase letter and a digit; at most 72 bytes (BCrypt limit); not on a short list of common passwords; must not contain the first part of your email or any 4+ letter part of your name. Passwords are stored only as salted BCrypt hashes (strength 12).

## Alert kinds
Every alert has `alertKind`: `OFFICIAL`, `SYSTEM_GENERATED`, `CITIZEN_REPORT` or `DEMO`, so the UI can never present a citizen report or demo record as an official warning.
