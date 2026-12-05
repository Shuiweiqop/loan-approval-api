# Requirements

Loan Application and Approval API. A portfolio project built with Spring Boot.

## 1. Purpose

Applicants apply for loans online. Loan officers review each application and approve or reject it.
When a loan is approved, the system generates a monthly repayment schedule.
Every status change is recorded in an audit log.

## 2. Roles

| Role | Description |
|---|---|
| APPLICANT | Registers an account, creates and submits loan applications, views own applications and repayment schedules |
| OFFICER | Reviews submitted applications, approves or rejects them. Officer accounts are created by database migration, not by self-registration |

## 3. User Stories

### US-01 Create a draft application
As an applicant, I want to create a loan application draft, so that I can complete it before submitting.

- Given I am logged in, when I save a draft with a product, amount and tenure, then the application status is DRAFT
- Given the amount or tenure is outside the product's limits, when I save, then the system returns 400 with the reason

### US-02 Submit an application
As an applicant, I want to submit my application, so that it enters the review process.

- Given the status is DRAFT, when I submit, then the status becomes SUBMITTED and the response says the application will be reviewed within 3 working days
- Given the status is not DRAFT, when I submit, then the system returns 409
- Given the application is not mine, when I submit, then the system returns 404

### US-03 View my applications
As an applicant, I want to see a list of my applications, so that I know the progress of each one.

- Given I am logged in, when I view the list, then I only see my own applications
- Given I request another applicant's application by ID, then the system returns 404 (not 403, so the ID's existence is not revealed)

### US-04 Take an application for review
As an officer, I want to take a submitted application, so that I can start reviewing it.

- Given the status is SUBMITTED, when I take it, then the status becomes UNDER_REVIEW and I am recorded as the assigned officer
- Given the status is not SUBMITTED, then the system returns 409
- Given two officers take the same application at the same time, then only one succeeds and the other receives 409 (optimistic locking)

### US-05 Reject an application
As an officer, I want to reject an application, so that unqualified applications are not approved.

- Given the status is UNDER_REVIEW and I am the assigned officer, when I reject with a reason, then the status becomes REJECTED and an audit log entry is recorded
- Given no reason is provided, then the system returns 400
- Given the status is not UNDER_REVIEW, then the system returns 409
- Given I am not the assigned officer, then the system returns 403

### US-06 Approve an application
As an officer, I want to approve an application, so that the applicant receives the loan.

- Given the status is UNDER_REVIEW and I am the assigned officer, when I approve, then the status becomes APPROVED, a repayment schedule is generated, and an audit log entry is recorded
- Given I am not the assigned officer, then the system returns 403
- Given the status is not UNDER_REVIEW, then the system returns 409

### US-07 View repayment schedule
As an applicant, I want to view the repayment schedule of an approved application, so that I know how much to pay each month.

- Given the status is APPROVED, when I view the schedule, then I see each installment's number, due date, principal, interest and remaining balance
- Given the status is not APPROVED, then the system returns 409

### US-08 Log in
As a user, I want to log in, so that I can use the system.

- Given the email and password are correct, when I log in, then the system returns 200 with a JWT and my role
- Given the email does not exist or the password is wrong, then the system returns 401 with the same message in both cases: "Invalid email or password"
- Given the email or password is empty, then the system returns 400

### US-09 Register
As a new user, I want to register, so that I can apply for a loan.

- Given the email is not taken and the password has at least 8 characters, when I register, then the system returns 201, the role is APPLICANT, and the password is stored as a BCrypt hash
- Given the email is already registered, then the system returns 409
- Given the email format is invalid or the password is too short, then the system returns 400

## 4. Out of Scope

- Actual repayments, payment tracking and overdue handling
- Withdrawing a submitted application
- CAPTCHA, email verification and password reset
- Email or push notifications
- File uploads (supporting documents)
- Admin UI for managing loan products (products are seeded by migration)
- Real credit scoring (a mock score is used)
- Microservices, message queues, caching
