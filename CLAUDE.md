# Kottabi — Backend

Spring Boot REST API for a Quranic school (kottab): students (élèves), teachers (enseignants), attendance (présence), memorization progress (progression), competitions (concours), participations, and AI-generated PDF reports.

Frontend lives in a sibling repo: `../Kottabi_Kottab_Management_System_FrontEnd` (React + Vite). It calls this API through a `/api` proxy (Vite dev → `localhost:8080`, nginx in Docker → `kottabi:8080`).

## Stack

- Java 21, Spring Boot 4.1, Spring Security (stateless JWT via jjwt 0.13), Spring Data JPA, MySQL 8, Flyway
- MapStruct + Lombok (annotation processors configured in `pom.xml`)
- Redis via `@Cacheable` / `@CacheEvict` (`@EnableCaching` in `KottabiApplication`)
- Spring AI (Google GenAI / Gemini) for reports: `RapportService` builds the student data and calls the model; the prompts are plain text in `src/main/resources/prompts/` (the user prompt is a `String.formatted` template, 6 `%s` in a fixed order). PDFBox + ICU4J render the Arabic PDF (`PdfRapportService`, fonts in `src/main/resources/fonts`)
- Spring Mail: generated passwords are emailed when an admin creates an élève/enseignant

## Commands

```bash
./mvnw spring-boot:run          # needs env vars below + MySQL + Redis
./mvnw test                     # unit tests (Mockito); CI runs `mvn -B clean verify`, so tests must pass
./mvnw -B clean package -DskipTests
docker compose up --build       # MySQL :3308, Redis :6379, API :8081
```

Required env (read from `.env`, which is gitignored): `SPRING_DATABASE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD`, `JWT_SECRET` (≥ 32 bytes, HS256), `GEMINI_API_KEY`, `CHAT_MODEL`, `CHAT_MODEL_VERSION`, `MAIL_HOST`, `SPRING_EMAIL`, `SPRING_EMAIL_PASSWORD`, optional `REDIS_HOST` / `REDIS_PORT`, `REPORTS_DIR` (default `./data/reports`), and `KOTTABI_ADMIN_USERNAME` / `KOTTABI_ADMIN_PASSWORD` (creates the first admin at startup when none exists; see `config/AdminBootstrap`). Swagger UI: `/swagger-ui.html`.

## Layout (`src/main/java/com/example/kottabi`)

- `controller/` — one controller per resource under `/api/<resource>`; authorization is `@PreAuthorize` on each method
- `services/` — interfaces; `services/ServiceImp/` — implementations (caching lives here)
- `models/` — JPA entities. `UserEntity` (SINGLE_TABLE inheritance, implements `UserDetails`) → `Admin`, `Eleve`, `Enseignant`
- `DTO/<Resource>DTO/` — request/response DTOs; `mapper/` — MapStruct mappers
- `config/` — security (`SecurityConfig`, `JwtAuthFilter`, `JwtUtil`), `AuthService`, `UserService`, OpenAPI
- `Exceptions/` — `GlobalExceptionHandler`, `ResourceNotFoundException`
- `src/main/resources/db/migration/` — Flyway migrations (`V<n>__description.sql`)

## Conventions

- Roles: `ADMIN`, `ENSEIGNANT`, `ELEVE`. The JWT carries `sub` = username and `role` = `ROLE_<ROLE>`; the frontend decodes both.
- List endpoints return Spring `Page<DTO>` (`page`, `size` query params, 0-based). Put `@Max(PageLimits.MAX_SIZE)` (1000) on every `size` param: each page/size is its own cache entry. The frontend reads `content`, `totalPages`, `totalElements`.
- Controllers return DTOs, never entities (entities hold the password hash). `/api/user` returns `UserResponseDTO`.
- Domain names are French (`ajouterEleve`, `consulterEleves`, `supprimer…`); keep the existing naming when adding methods.
- Every write method must `@CacheEvict` the cache that its reads use (names must match exactly), plus every cache whose DTOs embed that entity (e.g. an élève edit also evicts `presences`, `progressions`, `participations`, `concours`). Cache keys are prefixed (`'id:'`, `'username:'`, `'page:'`) so different lookups can't collide.
- Paged list queries that map to DTOs with nested entities declare `@EntityGraph(attributePaths = ...)` in the repository so associations load in the same SELECT. Don't put whole collections in list DTOs; expose a count (see `Concour.participantCount`, a `@Formula`).
- Dashboard counters come from `GET /api/stats` (one request); attendance counts from `GET /api/presence/counts`.
- Request DTOs carry the real validation (the frontend can be bypassed): every write body is `@Valid`. Participation notes are out of 20. One presence per élève per day and one participation per élève per concours (unique keys in V5): services check first and throw `ResponseStatusException(CONFLICT)` with a French message.
- Throw `ResourceNotFoundException` (404) for missing rows, never a bare `RuntimeException` (500). `GlobalExceptionHandler` maps auth errors to 401/403, bad input/enums to 400 and unique-constraint violations to 409.
- Schema changes go in a new Flyway migration, never by editing an applied one.
- An ELEVE may only read their own data: reuse the `verifierAccesEleve` check pattern on any `/eleve/{username}` endpoint.

## Gotchas

- Login is throttled per username (`config/LoginAttemptService`, in memory): 5 failures in 15 min lock it for 15 min, answered 429 with `Retry-After`. Accounts an admin creates have `mustChangePassword` (V6): login returns it, and `PasswordChangeRequiredFilter` answers 403 `code: PASSWORD_CHANGE_REQUIRED` to everything but `PATCH /api/auth/changePassword`, which clears it.
- Only `/api/auth/login` (and Swagger) is public. `/api/auth/register` is ADMIN-only; `changePassword` acts on the token's user, never a username from the body. A missing, invalid or expired token gets 401 from `config/JsonAuthenticationEntryPoint` (the frontend redirects 401 to /login); a valid token without the role gets 403.
- Generated report PDFs contain student data: they go to `kottabi.reports.dir`, which is gitignored. Never write them under `src/`.
- Redis keys look like `kottabi:<build time>:eleves::page:0-10-ASC` (`config/RedisCacheConfig`; the build time comes from build-info, `dev` without it), so a new build never reads entries serialized by an old one. `stats` is never evicted, it expires after 1 min. `allEntries` evictions use SCAN.
- Redis is optional at runtime: `config/CacheConfig` turns cache errors into misses (logged as `Cache … failed`), and the Redis timeouts are 500 ms. Entries that missed an eviction during an outage expire after `CACHE_TTL`.
- Flyway owns the schema (`ddl-auto=none`): an entity change without a matching migration fails at runtime. Enums are stored as strings (`@Enumerated(EnumType.STRING)`, VARCHAR columns since V3).
