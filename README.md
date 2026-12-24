# RevanthAssure: insurance policies and claims (Case Study 03)

| Part | Folder | Technology |
|---|---|---|
| Website | `frontend/` | React 18, Vite |
| API | `backend/` | Java 17 or newer, Spring Boot 3.3, JPA/Hibernate, Envers, Spring Security (JWT) |
| Database | `database/` and `backend/src/main/resources/db/` | PostgreSQL, PL/pgSQL, Flyway |

The built website is already inside the backend, so one program serves both.

## Run it

You need **Java 17+**, **Maven** and **PostgreSQL 14 to 16**.

1. **Create the database (once).** In pgAdmin, open the Query Tool on the `postgres` database and run the lines of `database/create_database.sql` one at a time. Or in a terminal:
   `psql -U postgres -f database/create_database.sql`
2. **Start.** Double-click `start-windows.bat`, or run `./start-mac-linux.sh`. The first start downloads libraries and takes a few minutes.
3. **Open http://localhost:8080**

Flyway creates every table, function, trigger, plan and demo record on the first start.

With Docker instead: copy `.env.example` to `.env`, change the values, and run `docker compose up --build`.

### Accounts (password for all: `Password@123`)

| Username | Name | Role |
|---|---|---|
| holder1, holder2 | Ravi Kumar, Priya Sharma | Policy holder |
| officer1, officer2 | Anil Reddy, Meera Joshi | Claims officer |
| manager1 | Kavitha Rao | Claims manager |
| auditor1 | Suresh Iyer | Auditor |

### If it does not start

| Message | What to do |
|---|---|
| `Connection to localhost:5432 refused` | Start the PostgreSQL service |
| `password authentication failed for user "revanth"` | Step 1 was not run, or set `DB_USERNAME` and `DB_PASSWORD` |
| `Port 8080 was already in use` | Close the other program, or set `PORT=8081` |
| `'mvn' is not recognized` | Install Maven and add it to PATH, or open `backend` in IntelliJ IDEA and run `InsuranceClaimsApplication` |

## A quick tour

1. Sign in as `holder1`. File a claim of ₹30,000 on Motor Shield and attach a PDF.
2. Sign in as `officer1`, open the claim and start the review. Approve is off, because the reviewer cannot approve.
3. Sign in as `officer2`, approve it, then settle it. The remaining cover goes down.
4. File a claim above ₹50,000: officers cannot approve it, `manager1` can.
5. Sign in as `auditor1` to see the reports and the audit log.

## PL/pgSQL in the database (`V2__functions_and_triggers.sql`)

| Object | Job |
|---|---|
| `next_number` | Claim, policy, application and receipt numbers |
| `calculate_premium` | Premium from cover and age |
| `check_claim_change` (trigger) | Allows only valid status changes, and stops a reviewer approving |
| `block_audit_change` (trigger) | The audit log cannot be edited or deleted |
| `notify_claim_change`, `notify_application_change` (triggers) | Create notifications |
| `expire_policies` (procedure) | Marks old policies as expired, once a day |
| `v_claims`, `v_policies`, `v_officers` and others (views) | Lists for the screens |

## API

Swagger UI: http://localhost:8080/swagger-ui.html. Every address starts with `/api/v1`.

| Area | Endpoints |
|---|---|
| Account | `POST /auth/login`, `/auth/register`, `/auth/forgot-password`, `/auth/reset-password`; `GET, PUT /me`; `POST /me/password` |
| Plans | `GET /plans`, `GET /plans/{code}/quote` |
| Applications | `GET, POST /applications`; `POST /applications/{id}/approve`, `/reject` |
| Policies | `GET, POST /policies`; `GET /policies/{id}`; `POST /policies/{id}/renew`; `GET /payments` |
| Claims | `GET, POST /claims`; `POST /claims/{id}/review`, `/approve`, `/reject`, `/escalate`, `/settle`, `/request-document`, `/documents` |
| Documents | `GET /documents/{id}/file`; `POST /documents/{id}/verify` |
| Staff | `GET /policy-holders`, `/officers`, `/reports/claims-summary`, `/audit`, `/contact` |

## Change the website

```
cd frontend
npm install
npm run dev      # http://localhost:5173, uses the backend on port 8080
npm run build    # puts the new version into the backend
```

Set `VITE_DEMO_LOGINS=false` before the build to hide the demo account buttons.

## Tests

`cd backend`, then `mvn test`. The tests use the `revanthassure_test` database from step 1.

## Settings

| Variable | Default |
|---|---|
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | local `revanthassure`, `revanth`, `revanth123` (development only) |
| `JWT_SECRET` | a development value; required in the `prod` profile |
| `SPRING_MAIL_HOST`, `SPRING_MAIL_PORT`, `SPRING_MAIL_USERNAME`, `SPRING_MAIL_PASSWORD` | not set. The password reset code is then written in the backend window |
| `SPRING_PROFILES_ACTIVE=prod` | no demo data, no default secrets |

Premiums are recorded in the `payments` table. No payment gateway is connected.
Photos: MIT-licensed UI kits by Creative Tim. Plans and prices are samples.
