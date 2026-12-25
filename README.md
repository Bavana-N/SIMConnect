# SIMConnect — SIM Activation Portal

A responsive full-stack SIM activation demonstration built on the existing SIM Activation Portal backend. The frontend is served by Spring Boot and calls the real REST controllers; no successful API responses or offer records are mocked in JavaScript.

> **Project/demo notice:** This is an educational project, not a production telecom activation service. The sample identity values are dummy database fixtures. Never enter a real Aadhaar number, government ID, password, or sensitive personal data into this demo.

## Features

- Responsive SIMConnect website with Home, Activate SIM, Offers, How it works, FAQs and About sections.
- Distinctive dark cyberpunk visual theme: midnight navy, indigo, neon violet and golden-yellow accents; no white page backgrounds.
- Responsive navigation, CSS SIM-card illustration, glowing cards, accessible form states and mobile layouts.
- Clearer customer-facing instructions, project information, eligibility notes and FAQ content.
- Five-stage activation UI with progress updated only after a successful backend response.
- Server-side HTTP session workflow binds each verification step to the SIM and customer selected at the start; steps cannot be completed out of order or against a different customer.
- SIM + service number validation against MySQL.
- SIM-specific offers rendered from `/api/sims/validate`, plus a database-backed public offers list from `/api/offers`.
- Registered email/date-of-birth validation.
- Personal name and confirm-email validation.
- Address save/update using the existing address DTO.
- Identity verification and SIM status activation using the existing identity DTO.
- Server validation/error messages, network error handling, loading state and duplicate-submit prevention.
- Same-origin frontend/backend deployment on port `8081` (no separate frontend server or CORS setup required).

## Technology stack

| Layer | Technology |
|---|---|
| Frontend | HTML5, CSS3, Vanilla JavaScript, Fetch API |
| Backend | Java 17, Spring Boot 3.2.5, Spring Web |
| Persistence | Spring Data JPA, Hibernate |
| Database | MySQL 8 |
| Build | Maven |

## Architecture

```text
Browser (HTML/CSS/JavaScript)
          |
          | Fetch API — same origin, port 8081
          v
Spring Boot static resources + REST controllers
          |
          v
Services -> Spring Data JPA repositories
          |
          v
MySQL database: SimPortal
```

The frontend is under `src/main/resources/static`. Its visual system uses midnight navy (`#080824`), dark indigo (`#171044`), neon purple (`#8b4dff`), electric violet (`#b16cff`) and golden yellow (`#ffc928`). The website intentionally avoids white section backgrounds and uses high-contrast text and dark form controls. The FAQ section uses native expandable details elements and requires no additional JavaScript dependency.  Spring Boot serves `index.html` at `/`, styles under `/css`, and JavaScript under `/js`. Existing Java packages, entities, DTOs, repositories, services, controller mappings and database table design are retained.

## Project structure

```text
Sim-Activation-Portal-main/
├── database/
│   └── clear_old_sample_records.sql
├── src/
│   ├── main/
│   │   ├── java/com/sim/portal/
│   │   │   ├── controller/       # CustomerController, SimController
│   │   │   ├── dto/              # Existing request/response DTOs
│   │   │   ├── entity/           # Customer, address, identity, SIM, offers
│   │   │   ├── exception/        # API error handling
│   │   │   ├── repository/       # Spring Data JPA repositories
│   │   │   └── service/          # Existing business logic
│   │   └── resources/
│   │       ├── static/
│   │       │   ├── index.html
│   │       │   ├── css/styles.css
│   │       │   └── js/{api.js,app.js}
│   │       ├── application.properties
│   │       └── data.sql
│   └── test/java/                # Automated tests (if added)
├── .vscode/frontend/             # Original frontend prototype retained
├── pom.xml
└── README.md
```

## Database setup

1. Install and start MySQL 8.
2. Create the database:

   ```sql
   CREATE DATABASE IF NOT EXISTS SimPortal;
   ```

3. Configure database credentials using environment variables (recommended):
   - `DB_URL` — defaults to `jdbc:mysql://localhost:3306/SimPortal?createDatabaseIfNotExist=true`
   - `DB_USERNAME` — defaults to `root`
   - `DB_PASSWORD` — defaults to `password` (change this for your local MySQL setup)
4. On startup, Hibernate updates the existing schema and Spring SQL initialization loads `src/main/resources/data.sql` (`INSERT IGNORE` sample rows).

The sample SQL includes:

| Record | SIM number | Service number | Status | Customer email | DOB | Dummy identity |
|---|---|---|---|---|---|---|
| SIM 1 | `1234567891234` | `1234567891` | active | `smith@abc.com` | `1990-12-12` | `1234567891234567` |
| SIM 2 | `1234567891235` | `1234567892` | inactive | `bob@abc.com` | `1998-12-12` | `1234567891234568` |

Use SIM 2 for the successful activation demonstration. The first SIM is intentionally already active and should be rejected by SIM validation.

> `data.sql` uses `INSERT IGNORE`, so it will not overwrite existing rows. If your database already contains older sample rows, inspect them before running `database/clear_old_sample_records.sql`. That cleanup script deletes project table data and should only be used when you intentionally want to reset the demo database.

## Run locally

### 1. Start the backend and website

From the folder containing `pom.xml`:

```bash
mvn spring-boot:run
```

Or, on Windows when Maven Wrapper files are available:

```powershell
.\mvnw.cmd spring-boot:run
```

Open **http://localhost:8081/**. The frontend and API share the same origin. Do not open the HTML file directly with `file://` and do not use the old `.vscode/frontend` copy for the completed application.

### 2. Build the application

```bash
mvn clean package
```

### 3. Database credential example (PowerShell)

```powershell
$env:DB_USERNAME="root"
$env:DB_PASSWORD="your_mysql_password"
mvn spring-boot:run
```

## API documentation

The following mappings are taken from the existing `SimController` and `CustomerController`. Request fields match the existing DTOs.

| Method | Endpoint | Request JSON | Successful response |
|---|---|---|---|
| POST | `/api/sims/validate` | `{"simNumber":"1234567891235","serviceNumber":"1234567892"}` | Array of `SimOffers` |
| GET | `/api/sims` | None | Array of `SimDetails` |
| GET | `/api/offers` | None | Array of `SimOffers` |
| POST | `/api/sims` | `{"simNumber":"1234567891236","serviceNumber":"1234567893","simStatus":"inactive"}` | Created `SimDetails` |
| POST | `/api/customers/basic-validation` | `{"email":"bob@abc.com","dob":"1998-12-12"}` | `{"message":"..."}` |
| POST | `/api/customers/personal-validation` | `{"firstName":"Bob","lastName":"Sam","confirmEmail":"bob@abc.com"}` | `{"message":"..."}` |
| PUT | `/api/customers/address` | `{"uniqueIdNumber":"1234567891234568","address":"Vijaynagar","city":"Mysore","pincode":"567017","state":"Karnataka"}` | Saved `CustomerAddress` |
| POST | `/api/customers/id-validation` | `{"uniqueIdNumber":"1234567891234568","firstName":"Bob","lastName":"Sam","dateOfBirth":"1998-12-12"}` | `{"message":"..."}` |

### Existing validation constraints

- SIM number: exactly 13 digits.
- Service number: exactly 10 digits.
- Basic details: email and `yyyy-MM-dd` date of birth.
- Personal names: 1–15 English letters; confirm email must match.
- Address: maximum 25 characters; city/state letters and spaces; six-digit PIN.
- Identity: 16-digit unique ID; name and date of birth must match both customer and identity records.
- An already active SIM returns a conflict response.

Error responses use the existing global handler shape:

```json
{
  "timestamp": "2026-12-24T12:00:00",
  "status": 400,
  "error": "Bad Request",
  "message": "Validation message"
}
```

## Test the demo workflow

1. Start MySQL and the Spring Boot application.
2. Open `http://localhost:8081/`.
3. For a valid inactive SIM, enter SIM `1234567891235` and service number `1234567892`.
4. Review the offers returned by the backend.
5. Verify basic details with `bob@abc.com` and `1998-12-12`.
6. Verify personal details with `Bob`, `Sam`, and `bob@abc.com`.
7. Save an address with dummy ID `1234567891234568`, address `Vijaynagar`, city `Mysore`, PIN `567017`, state `Karnataka`.
8. Verify identity with dummy ID `1234567891234568`, name `Bob Sam`, and DOB `1998-12-12`.
9. Check the database: `SimDetails` record for SIM 2 should now have `simStatus = 'active'`.

### Negative scenarios to verify

| Scenario | Expected behaviour |
|---|---|
| Unknown SIM/service pair | Backend returns invalid SIM details; progress does not advance |
| SIM 1 already active | Backend returns `SIM already active`; progress does not advance |
| Incorrect email or DOB | Basic validation fails; progress does not advance |
| Incorrect customer name/email | Personal validation fails; progress does not advance |
| Invalid address/PIN/city/state | Browser and/or backend validation rejects the request |
| Wrong identity number/name/DOB | Identity validation fails; SIM remains unchanged |
| Double click on submit | Submit button is disabled while the request is in flight |
| Backend unavailable | A server connection message is displayed |

## Important implementation notes and current backend limitations

- The `/api/sims/validate` endpoint returns offers for the submitted SIM. The public Offers section loads records from `GET /api/offers`; the activation form displays offers returned for the validated SIM.
- The existing address DTO accepts `uniqueIdNumber` optionally. The frontend asks for it because the existing service only attaches the saved address to a customer when this value is supplied.
- The personal-details DTO uses `confirmEmail` (not a field named `email`); the frontend sends that exact property. The address step requires the 16-digit demo identity number so the saved address is linked to the matching customer record.
- The current identity endpoint performs a database comparison using a 16-digit value. It is not a government identity gateway and must only be used with the dummy fixtures for demonstrations.
- The backend uses an HTTP session to bind the selected SIM to the customer verified in the basic-details step. Personal details, address, and identity requests must match that customer, and the final successful activation clears the workflow session state.
- No separate automated end-to-end test database was supplied. Run the manual scenarios above against a disposable local database before a project presentation.

## License / attribution

This repository is a student project. Retain applicable original project attribution when redistributing the source.
