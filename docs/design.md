# Design

## 1. Tech Stack

| Layer | Choice |
|---|---|
| Backend | Java 21, Spring Boot 4.2 (Web MVC, Data JPA, Validation, Security) |
| Database | PostgreSQL on Neon (H2 for tests) |
| Migrations | Flyway |
| Backend hosting | Render (Docker) |
| Frontend | React, TypeScript, Vite, Tailwind CSS |
| Frontend hosting | Vercel |
| CI | GitHub Actions |

## 2. Data Model

### users
| Column | Type | Notes |
|---|---|---|
| id | BIGINT | PK |
| email | VARCHAR(255) | unique |
| password | VARCHAR(255) | BCrypt hash |
| role | VARCHAR(20) | APPLICANT or OFFICER |
| created_at | TIMESTAMP | |

### loan_products
| Column | Type | Notes |
|---|---|---|
| id | BIGINT | PK |
| name | VARCHAR(100) | |
| description | TEXT | |
| annual_interest_rate | DECIMAL(5,2) | e.g. 6.50 |
| min_amount | DECIMAL(15,2) | |
| max_amount | DECIMAL(15,2) | |
| min_tenure_months | INT | |
| max_tenure_months | INT | |

### loan_applications
| Column | Type | Notes |
|---|---|---|
| id | BIGINT | PK |
| applicant_id | BIGINT | FK to users |
| product_id | BIGINT | FK to loan_products |
| officer_id | BIGINT | FK to users, nullable until assigned |
| amount | DECIMAL(15,2) | |
| tenure_months | INT | |
| status | VARCHAR(20) | see state machine |
| rejection_reason | TEXT | nullable |
| version | BIGINT | optimistic locking |
| created_at | TIMESTAMP | |
| submitted_at | TIMESTAMP | nullable |

### repayment_schedules
| Column | Type | Notes |
|---|---|---|
| id | BIGINT | PK |
| application_id | BIGINT | FK to loan_applications |
| installment_number | INT | 1 to tenure_months |
| due_date | DATE | |
| principal | DECIMAL(15,2) | |
| interest | DECIMAL(15,2) | |
| remaining_balance | DECIMAL(15,2) | |

### audit_logs
| Column | Type | Notes |
|---|---|---|
| id | BIGINT | PK |
| application_id | BIGINT | FK to loan_applications |
| actor_id | BIGINT | FK to users |
| from_status | VARCHAR(20) | nullable for creation |
| to_status | VARCHAR(20) | |
| note | TEXT | e.g. rejection reason |
| created_at | TIMESTAMP | |

### Relationships

```
users             1 --- N  loan_applications   (applicant_id)
users             1 --- N  loan_applications   (officer_id, nullable)
loan_products     1 --- N  loan_applications   (product_id)
loan_applications 1 --- N  repayment_schedules (application_id)
loan_applications 1 --- N  audit_logs          (application_id)
users             1 --- N  audit_logs          (actor_id)
```

Money columns use DECIMAL in the database and BigDecimal in Java. Floating point types are never used for money.

## 3. State Machine

| From | Action | To | Who |
|---|---|---|---|
| (none) | create | DRAFT | APPLICANT |
| DRAFT | submit | SUBMITTED | APPLICANT (owner) |
| SUBMITTED | assign | UNDER_REVIEW | OFFICER |
| UNDER_REVIEW | approve | APPROVED | OFFICER (assigned) |
| UNDER_REVIEW | reject | REJECTED | OFFICER (assigned) |

APPROVED and REJECTED are terminal states. Any transition not listed above returns 409.
A rejected applicant must create a new application, so the history of the old one stays intact.

## 4. API

| Story | Method | Path | Who |
|---|---|---|---|
| US-09 | POST | /api/auth/register | Anyone |
| US-08 | POST | /api/auth/login | Anyone |
| US-01 | POST | /api/applications | APPLICANT |
| US-02 | POST | /api/applications/{id}/submit | APPLICANT (owner) |
| US-03 | GET | /api/applications?status= | APPLICANT sees own only; OFFICER sees all |
| | GET | /api/applications/{id} | APPLICANT (owner) or OFFICER |
| US-04 | POST | /api/applications/{id}/assign | OFFICER |
| US-05 | POST | /api/applications/{id}/reject | OFFICER (assigned) |
| US-06 | POST | /api/applications/{id}/approve | OFFICER (assigned) |
| US-07 | GET | /api/applications/{id}/schedule | APPLICANT (owner) |

### Design decisions

- Status changes use action endpoints (POST /{id}/approve) instead of PUT or PATCH on the status field. The client can only request an action; the server decides whether the transition is allowed. This prevents an applicant from setting their own status to APPROVED.
- The "own applications only" rule is enforced in the backend query, not only hidden in the frontend.
- Requests for another applicant's application return 404 instead of 403, so the existence of the ID is not revealed.
- Login failures return the same message whether the email or the password is wrong, to prevent account enumeration.

## 5. Error Responses

| Status | When |
|---|---|
| 400 | Validation failed (body lists field errors) |
| 401 | Not logged in or invalid credentials |
| 403 | Logged in but not allowed (e.g. not the assigned officer) |
| 404 | Not found, or not owned by the current applicant |
| 409 | State transition not allowed, duplicate email, or concurrent update |
