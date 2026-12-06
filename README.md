# Loan Application & Approval API

A loan workflow backend built with Spring Boot. Applicants apply for a loan, officers review and approve or reject it, an approval generates a monthly repayment schedule, and every status change is written to an audit log.

I built this to learn Spring Boot properly, following a small SDLC: requirements first ([docs/requirements.md](docs/requirements.md)), then design ([docs/design.md](docs/design.md)), then one feature branch and pull request per user story, with CI running the tests on every PR.

## Live demo

| | URL |
|---|---|
| Frontend (React) | https://loan-approval-web.vercel.app |
| API | https://loan-approval-api-i5iu.onrender.com |
| Health check | https://loan-approval-api-i5iu.onrender.com/api/health |
| Frontend repo | https://github.com/Shuiweiqop/loan-approval-web |

The API runs on Render's free tier, which sleeps after 15 minutes without traffic. The first request after that can take about 50 seconds. The frontend shows a banner while the server wakes up.

### Demo accounts

| Role | Email | Password |
|---|---|---|
| Applicant | demo@loan-demo.com | demo12345 |
| Loan officer | officer@loan-demo.com | officer123 |

You can also register a new account. Registration always creates an applicant; officers only exist through a database migration.

Try it: log in as the applicant, create and submit an application, then log in as the officer, assign it to yourself and approve it. The applicant can then see the repayment schedule and the full status history.

## Architecture

```mermaid
flowchart LR
    U[Browser] --> FE["React + TypeScript<br/>Vite, Tailwind<br/>(Vercel)"]
    FE -- "HTTPS + JSON<br/>Authorization: Bearer JWT" --> API

    subgraph Render["Render (Docker, Singapore)"]
        API["Spring Boot 4.2 / Java 21"]
        API --> SEC["Spring Security<br/>JWT resource server, CORS"]
        SEC --> CTRL["Controllers<br/>auth, products, applications"]
        CTRL --> SVC["ApplicationService<br/>@Transactional"]
        SVC --> DOM["LoanApplication entity<br/>state machine rules"]
        SVC --> CALC["RepaymentCalculator<br/>BigDecimal amortization"]
        SVC --> REPO["Spring Data JPA repositories"]
    end

    REPO --> DB[("PostgreSQL<br/>(Neon, Singapore)<br/>schema by Flyway V1-V7")]

    GH["GitHub"] -- "PR: mvn test<br/>(GitHub Actions)" --> CI["CI"]
    GH -- "merge to main<br/>auto-deploy" --> Render
    GH -- "merge to main<br/>auto-deploy" --> FE
```

### Application status flow

```mermaid
stateDiagram-v2
    [*] --> DRAFT: applicant creates
    DRAFT --> SUBMITTED: applicant submits
    SUBMITTED --> UNDER_REVIEW: officer assigns to self
    UNDER_REVIEW --> APPROVED: assigned officer approves
    UNDER_REVIEW --> REJECTED: assigned officer rejects (reason required)
    APPROVED --> [*]
    REJECTED --> [*]
```

Any other transition returns `409 Conflict`. APPROVED and REJECTED are final; a rejected applicant creates a new application, so the old one keeps its history.

### Packages

```
com.ng.loan
├── auth          register, login, JWT issuing (TokenService), current user from the token
├── user          User entity, roles APPLICANT / OFFICER
├── product       loan products (seeded by migration) and their limits
├── application   LoanApplication entity + state machine, service, controller, exceptions
├── repayment     RepaymentCalculator and the installment table
├── audit         AuditLog entity, one row per status change
├── config        SecurityConfig (stateless, JWT, CORS, method security)
└── common        GlobalExceptionHandler, health endpoint
```

## Tech stack

| Layer | Choice |
|---|---|
| Language / framework | Java 21, Spring Boot 4.2 (Web MVC, Data JPA, Validation, Security OAuth2 Resource Server) |
| Database | PostgreSQL on Neon in production, H2 in PostgreSQL mode for local runs and tests |
| Schema | Flyway migrations, `ddl-auto=validate` |
| Auth | Stateless JWT (HS256), BCrypt password hashes, role-based `@PreAuthorize` |
| Tests | JUnit 5, AssertJ, Mockito |
| CI/CD | GitHub Actions runs the tests on every PR; Render and Vercel deploy on merge to `main` |
| Hosting | Render (multi-stage Docker image, non-root user), Vercel for the frontend |

## API

| Method | Path | Who | Notes |
|---|---|---|---|
| POST | `/api/auth/register` | anyone | always creates an APPLICANT, `201` |
| POST | `/api/auth/login` | anyone | returns a JWT valid for 60 minutes |
| GET | `/api/products` | logged in | loan products with their limits |
| POST | `/api/applications` | APPLICANT | creates a DRAFT, amount and tenure checked against the product |
| GET | `/api/applications?status=` | logged in | applicants see only their own, officers see all |
| GET | `/api/applications/{id}` | owner or OFFICER | |
| POST | `/api/applications/{id}/submit` | APPLICANT (owner) | DRAFT to SUBMITTED |
| POST | `/api/applications/{id}/assign` | OFFICER | SUBMITTED to UNDER_REVIEW |
| POST | `/api/applications/{id}/approve` | OFFICER (assigned) | creates the repayment schedule |
| POST | `/api/applications/{id}/reject` | OFFICER (assigned) | body: `{ "reason": "..." }` |
| GET | `/api/applications/{id}/schedule` | owner or OFFICER | only after approval |
| GET | `/api/applications/{id}/history` | owner or OFFICER | audit log entries |
| GET | `/api/health` | anyone | used to wake the server |

Error codes: `400` validation, `401` not logged in or wrong credentials, `403` wrong role or not the assigned officer, `404` not found or not yours, `409` illegal transition, duplicate email, or a concurrent update.

## Design decisions

**Status changes are actions, not field updates.** There is no `PATCH /applications/{id}` with a `status` field. The client calls `POST /{id}/approve` and the server decides whether that transition is allowed. This makes it impossible for an applicant to send `"status": "APPROVED"`.

**The state machine lives in the entity.** `LoanApplication.approve(officer)` checks the current status and that the caller is the assigned officer before changing anything. The service only loads, calls the method, and records the audit entry. The rules are unit tested without Spring or a database.

**Optimistic locking for concurrent officers.** `loan_applications` has a `version` column mapped with `@Version`. If two officers try to assign the same application at the same moment, both read version 0, the first update succeeds and bumps it to 1, and the second update matches zero rows and fails. The exception handler turns that into `409 Conflict`.

I tested this against the running API by sending three `assign` requests in parallel for the same application. The result was exactly one `200` and two `409`, and the audit log had one entry, not three. Without `@Version` all three would succeed and the last write would silently win.

**404 instead of 403 for other people's applications.** An applicant who asks for someone else's application gets `404`, the same as an ID that does not exist. A `403` would confirm that the ID exists.

**Same message for every login failure.** Wrong email and wrong password both return `401 Invalid email or password`, so the login endpoint cannot be used to find out which emails are registered.

**Money is BigDecimal end to end.** Columns are `DECIMAL(15,2)`, Java uses `BigDecimal`, and comparisons use `compareTo` (because `new BigDecimal("1.0").equals(new BigDecimal("1.00"))` is false). The amortization formula runs with `MathContext.DECIMAL128` and only rounds to cents (`HALF_UP`) at the end. The last installment absorbs the leftover rounding so the principal adds up exactly. Example: RM 20,000 at 6.5% over 24 months gives RM 890.93 per month.

**Approve, schedule and audit in one transaction.** Approving changes the status, inserts all installments, and writes the audit row inside one `@Transactional` method. If any step fails, none of it is saved.

**Avoiding N+1 queries.** Listing applications loads the applicant and product with `@EntityGraph` in one query instead of one extra query per row. `spring.jpa.open-in-view` is turned off so lazy loading cannot quietly happen in the controller.

**The schema belongs to Flyway.** Hibernate only validates that entities match the tables. Every change is a new migration; applied migrations are never edited. The demo applicant (V7) is inserted with `WHERE NOT EXISTS` because production already had that user.

## Running locally

Requires JDK 21.

```bash
./mvnw spring-boot:run      # http://localhost:8081, in-memory H2
./mvnw test                 # unit tests
```

H2 console: http://localhost:8081/h2-console (JDBC URL `jdbc:h2:mem:loan`). `requests.http` has ready-made requests for IntelliJ's HTTP client.

Production uses the `prod` profile and reads `DATABASE_URL`, `DATABASE_USERNAME`, `DATABASE_PASSWORD`, `JWT_SECRET` and `CORS_ALLOWED_ORIGINS` from environment variables. No secrets are stored in the repository.

## Tests

- `LoanApplicationTest`: every allowed and forbidden transition, including a non-assigned officer and terminal states
- `ApplicationServiceTest`: service logic with Mockito (product limits, no schedule or audit row when a transition fails)
- `RepaymentCalculatorTest`: amortization amounts checked against hand calculations, zero interest, due dates
- `LoanApiApplicationTests`: the Spring context starts and all Flyway migrations apply

## Known limitations

- No refresh tokens; the JWT expires after 60 minutes and the user logs in again.
- The token is kept in `localStorage` on the frontend. An httpOnly cookie would be safer against XSS.
- No pagination on the application list.
- No rate limiting on login.
- Officers assign applications to themselves; there is no supervisor role or workload balancing.
- Out of scope on purpose: credit scoring, document upload, payments, notifications. See [docs/requirements.md](docs/requirements.md).
