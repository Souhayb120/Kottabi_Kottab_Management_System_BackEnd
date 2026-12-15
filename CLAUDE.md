# Kottabi — Backend

Spring Boot REST API for a Quranic school (kottab): students (élèves), teachers (enseignants), attendance (présence), memorization progress (progression), competitions (concours), participations, and AI-generated PDF reports.

Frontend lives in a sibling repo: `../Kottabi_Kottab_Management_System_FrontEnd` (React + Vite). It calls this API through a `/api` proxy (Vite dev → `localhost:8080`, nginx in Docker → `kottabi:8080`).

## Current state and next steps (2026-12-15): start here

Everything is merged into `main` and pushed in both repos; CI passes. Deploy backend and frontend together: the login page calls the new "forgot password" endpoints, and the first start runs migration V8. Update this section when an item is done.

Done on 2026-12-15: one-screen roll call (`GET`/`PUT /api/presence/appel`, frontend page `/presence/appel`, Presence and roll call in the teacher menu); login video re-encoded (4 MB to 0.8 MB, no audio); sidebar opens on hover; new browser-tab icon. The local dev database holds made-up demo data (12 élèves, 3 enseignants, password `Kottabi@2026`).

Done since 2026-12-12: lists newest first (presence, progression, participation); designed Arabic/French password email with the username (`src/main/resources/email/`); self-service "forgot password" (code by email, three steps on the login page). Frontend: load errors with retry, named delete dialogs, readable sizes and contrast, written-out dates, no false "server unreachable" toast on cancelled requests, animated sidebar that folds to icons.

Open, most important first:

1. **The GitHub repo is still public** (checked 2026-12-15) and its history holds old report PDFs (`src/main/resources/reports/`, student data). The owner makes it private first. Then rewrite the history: tested on a separate copy (`git filter-branch --index-filter 'git rm -r -q --cached --ignore-unmatch src/main/resources/reports' -- --branches --tags`: 59 commits kept, final files identical). The force-push to `main` needs the owner's explicit yes. Afterwards move local `main` to it without losing uncommitted work, and delete the local `login-hardening` branch (it still holds the PDFs).
2. The owner revokes the old mail app password and puts a new one in `.env`. Gmail SMTP accepted a test email on 2026-12-14 with the current one.
3. On a server, set `CORS_ALLOWED_ORIGINS`, `FRONTEND_URL` (login button in emails) and `MYSQL_ROOT_PASSWORD`. MySQL reads the password only when its volume is first created; for an existing volume, change it inside MySQL first.
4. Check by hand: "forgot password" end to end with the real backend and a real inbox (only a fake server was used); how the new emails look in Gmail and on a phone (the owner has not confirmed); one report with the real Gemini (its percentage against the student's presences); the frontend screens on a real phone with real data; MySQL 8 and a running Redis (only MariaDB 10.11 and Redis down were tested).
5. Check the Docker network: the frontend's compose file expects `kottabi_backend_default`, but this one sets no project name, so Docker probably names it after the folder.
6. Delete unused things: `spring-ai-starter-model-ollama` (unless `CHAT_MODEL` is `ollama`), `jackson-datatype-jsr310`, `--enable-preview` in `pom.xml`, `JwtUtil.extractRole`, `PdfRapportService.leftEdge` and its empty-line helpers, the ignored `password` field in `EleveRequestDTO`/`EnseignantRequestDTO`, `desktop.ini`, `conception/` (same images as `docs/`).
7. Known limits: "forgot password" tells whether a username or email exists (the owner's choice); an account without an email (such as the bootstrap admin) can't use it or the admin reset; PDFs of élèves deleted before the cleanup was added remain in `data/reports`; a verse number is not checked against its surah.

## Stack

- Java 21, Spring Boot 4.1, Spring Security (stateless JWT via jjwt 0.13), Spring Data JPA, Flyway. MySQL 8 in Docker; the local dev database is XAMPP's MariaDB (Hibernate warns about its version, harmless so far)
- MapStruct + Lombok (annotation processors configured in `pom.xml`)
- Redis via `@Cacheable` / `@CacheEvict` (`@EnableCaching` in `KottabiApplication`)
- Spring AI (Google GenAI / Gemini) for reports: `RapportService` builds the student data and calls the model; the prompts are plain text in `src/main/resources/prompts/` (the user prompt is a `String.formatted` template, 6 `%s` in a fixed order). PDFBox + ICU4J render the Arabic PDF (`PdfRapportService`, fonts in `src/main/resources/fonts`)
- Spring Mail: generated passwords are emailed (`@Async`) when an admin creates an élève/enseignant; a password reset waits for the mail server (`sendPasswordNow`). HTML page in `src/main/resources/email/` (tables and inline styles only, logo as an inline PNG: Gmail shows no SVG)

## Commands

Build and run with **JDK 21** (`JAVA_HOME=~/.jdks/openjdk-21.0.2` on this machine: the default `java` is 8, and JDK 25 fails with "invalid source release 21 with --enable-preview").

```bash
./mvnw spring-boot:run          # needs the env vars below + MySQL + Redis
./mvnw test                     # unit tests (Mockito, MockMvc standalone); no DB or Redis needed
./mvnw -B clean verify          # what CI runs (.github/workflows/ci.yml): tests must pass
docker compose up -d redis      # Redis only, :6379 (Docker Desktop needs WSL on Windows)
docker compose up --build       # MySQL :3308 and Redis :6379 (this machine only), API :8081
```

To try the real app without touching the dev database: start XAMPP's `mysqld` on an empty data folder (`mysql_install_db.exe --datadir=...`) and another port, then run the packaged jar with `SPRING_DATABASE_URL`, `SERVER_PORT`, dummy keys and `KOTTABI_ADMIN_*` set.

Env vars live in `.env` (gitignored). Spring does **not** read `.env` itself: the IDE run configuration injects it; from a shell use `set -a; . ./.env; set +a` first. Required: `SPRING_DATABASE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD`, `JWT_SECRET` (≥ 32 bytes, HS256), `GEMINI_API_KEY`, `CHAT_MODEL`, `CHAT_MODEL_VERSION`, `MAIL_HOST`, `SPRING_EMAIL`, `SPRING_EMAIL_PASSWORD`. Optional: `REDIS_HOST` / `REDIS_PORT`, `CACHE_TTL` (10m), `REDIS_CONNECT_TIMEOUT` / `REDIS_TIMEOUT` (500ms), `REPORTS_DIR` (`./data/reports`), `CORS_ALLOWED_ORIGINS` (comma-separated frontend addresses; default localhost 8080 and 5173), `FRONTEND_URL` (login button in emails; no button when empty), `MYSQL_ROOT_PASSWORD` (Docker Compose only), `KOTTABI_ADMIN_USERNAME` / `KOTTABI_ADMIN_PASSWORD` (creates the first admin at startup when none exists, `config/AdminBootstrap`). Swagger UI: `/swagger-ui.html`.

## Layout (`src/main/java/com/example/kottabi`)

- `controller/` — one controller per resource under `/api/<resource>`; authorization is `@PreAuthorize` on each method. `PageLimits.MAX_SIZE` caps list `size`
- `services/` — interfaces; `services/ServiceImp/` — implementations (caching and duplicate checks live here)
- `models/` — JPA entities. `UserEntity` (SINGLE_TABLE inheritance, implements `UserDetails`) → `Admin`, `Eleve`, `Enseignant`
- `DTO/<Resource>DTO/` — request/response DTOs (request DTOs carry the validation); `mapper/` — MapStruct mappers
- `config/` — security (`SecurityConfig`, `JwtAuthFilter`, `JwtUtil`, `JsonAuthenticationEntryPoint`, `PasswordChangeRequiredFilter`, `LoginAttemptService`), `AuthService`, `UserService`, `AdminBootstrap`, caching (`CacheConfig`, `RedisCacheConfig`), OpenAPI
- `Exceptions/` — `GlobalExceptionHandler`, `ResourceNotFoundException`, `TooManyLoginAttemptsException`
- `src/main/resources/db/migration/` — Flyway: V1 tables, V2 foreign keys, V3 enums as strings, V4 index on `presence.date`, V5 unique presence/participation, V6 `must_change_password`, V7 deleting an enseignant keeps their progressions/participations (`enseignant_id` becomes null), V8 "forgot password" code columns
- Tests: `src/test/java/com/example/kottabi/Config/` (capital C, package `...Config`) and `.../services/ServiceImp/`. On Windows `Config` and `config` are the same folder: tests for `config/` classes go in the `Config` package and import them.

## Conventions

- Roles: `ADMIN`, `ENSEIGNANT`, `ELEVE`. The JWT carries `sub` = username and `role` = `ROLE_<ROLE>`; the frontend decodes both.
- Domain names are French (`ajouterEleve`, `consulterEleves`, `supprimer…`); keep the existing naming when adding methods.
- Controllers return DTOs, never entities (entities hold the password hash). `/api/user` returns `UserResponseDTO`.
- List endpoints return Spring `Page<DTO>` (`page`, `size` query params, 0-based; the frontend reads `content`, `totalPages`, `totalElements`). Put `@Max(PageLimits.MAX_SIZE)` (1000, what the frontend's select options request) on every `size` param.
- Paged list queries that map to DTOs with nested entities declare `@EntityGraph(attributePaths = ...)` so associations load in the same SELECT. Don't put whole collections in list DTOs; expose a count (see `Concour.participantCount`, a `@Formula`).
- Dashboard counters come from `GET /api/stats` (one request); attendance counts from `GET /api/presence/counts`.
- Roll call: `GET /api/presence/appel?date=` returns the day's presences; `PUT /api/presence/appel` with `{ date, presences: [{ eleveId, statut }] }` creates or updates them in one transaction. An unknown élève → 404, the same élève twice → 400; either way nothing is saved.
- Validation lives on request DTOs (the frontend can be bypassed) and every write body is `@Valid`. Participation notes are out of 20; verses are 1..286 with `versetFin >= versetDebut`.
- Uniqueness: one presence per élève per day, one participation per élève per concours (V5). Services check first and throw `ResponseStatusException(CONFLICT)` with a French message; `GlobalExceptionHandler` maps a race on the same keys to that message.
- Errors: throw `ResourceNotFoundException` (404) for missing rows, never a bare `RuntimeException` (500). Every error body is `{ timestamp, status, error, message }` (validation errors: `field → message`); bad input/enums → 400, unique violations → 409, unexpected → 500 with internals hidden.
- An ELEVE may only read their own data: copy the `#username == authentication.name` `@PreAuthorize` rule onto any `/eleve/{username}` endpoint and add it to `OwnDataAccessTest`.
- An ENSEIGNANT writes progressions/participations only in their own name (`AccesEnseignant`): `enseignantId` from the body counts only for an ADMIN, and editing another enseignant's row is 403.
- The presence, progression and participation lists are sorted newest first, so a new entry shows on page 1.
- A student's presences and progressions are returned newest first, by the paged `/eleve/{username}` endpoints and by `/api/eleve/me` (`@OrderBy` in `Eleve`): the frontend takes the first progression as the latest.
- The text limits on account DTOs (`@Size`) match the column sizes. Without them a too-long value comes back as a false "already exists" 409.
- Schema changes go in a new Flyway migration (`ddl-auto=none`), never by editing an applied one. Enums are stored as strings (`@Enumerated(EnumType.STRING)`).

## Auth

- Only `/api/auth/login`, `/api/auth/forgotPassword`, `/api/auth/verifyResetCode`, `/api/auth/resetPassword` (and Swagger) are public. `/api/auth/register` is ADMIN-only; `changePassword` acts on the token's user, never a username from the body.
- No, invalid or expired token → 401 (`JsonAuthenticationEntryPoint`; the frontend sends 401 to /login). Valid token without the role → 403.
- Login is throttled per username in memory (`LoginAttemptService`): 5 failures in 15 min lock it for 15 min → 429 with `Retry-After`, checked before the password. Per instance, reset on restart. `UserService.loadUserByUsername` compares names with the same `key()`, because the database ignores accents: otherwise `ádmin` would get extra guesses on `admin`.
- Forgotten password: `POST /api/user/{id}/resetPassword` (ADMIN) emails a new generated password and sets `mustChangePassword`; if the email fails it answers 502 and the old password stays.
- Self-service: `forgotPassword` (username or email) emails a 6-digit code (`@Async`, at most one per minute per account); an unknown account gets 404 and one without email 400 (the owner chose to say so, which lets anyone test whether an account exists). `verifyResetCode` checks the code without using it up, for the code step. `resetPassword` checks it again (BCrypt hash, 15 min, 5 wrong tries erase it), sets the password, clears `mustChangePassword` and the login lock, and returns a login token.
- Accounts an admin creates start with `mustChangePassword`. Login returns it; `PasswordChangeRequiredFilter` answers 403 `code: PASSWORD_CHANGE_REQUIRED` to everything except `PATCH /api/auth/changePassword`, which clears it (and refuses a new password equal to the old one).

## Reports

- `RapportServiceImpl.resumerPresences` computes last month's attendance in Java and the model only repeats it. A late arrival counts as attended, an excused absence as absent.
- `PdfRapportService` drops characters the Amiri font can't draw (emoji), and treats a line as a heading only up to 30 letters.
- Deleting an élève (`/api/eleve/{id}` or `/api/user/{id}`) deletes their PDF first; if that fails, the account stays.

## Caching

- Every write method must `@CacheEvict` the cache its reads use (names must match exactly), plus every cache whose DTOs embed that entity (an élève edit also evicts `presences`, `progressions`, `participations`, `concours`). Keys are prefixed (`'id:'`, `'username:'`, `'page:'`, `'eleve:'`...) so lookups can't collide.
- Keys look like `kottabi:<build time>:eleves::page:0-10-asc` (`RedisCacheConfig`; build time from build-info, `dev` without it), so a new build never reads entries Java-serialized by an old one. Cached DTOs must be `Serializable`.
- `stats` is never evicted: it expires after 1 min. `allEntries` evictions use SCAN, not KEYS.
- Redis is optional at runtime: `CacheConfig` turns cache errors into misses (one `Cache … failed` warning), and Redis timeouts are 500 ms. Entries that missed an eviction during an outage expire after `CACHE_TTL`.

## Gotchas

- Generated report PDFs contain student data: they go to `kottabi.reports.dir` (gitignored). Never write them under `src/`. Older PDFs still exist in git history.
- Flyway owns the schema: an entity change without a matching migration fails at runtime, and a build older than the database's latest migration refuses to start.
- `@Component` `OncePerRequestFilter`s are also auto-registered as servlet filters; `PasswordChangeRequiredFilter` is created with `new` in `SecurityConfig` on purpose.
