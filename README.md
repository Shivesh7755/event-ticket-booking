# Event Ticket Booking System

A full-stack event ticket booking application built for the Incubyte **TDD Kata: Event Ticket Booking System**.

Users can register, log in, browse upcoming events, search and filter events, book tickets, view their bookings, and cancel eligible bookings. Administrators can create, update, and delete events and manage available seats.

The application uses Java, Spring Boot, React, and MySQL. Its development process involved a staged Test-Driven Development workflow with backend and frontend automated tests.

---

## Contents

1. [Features](#features)
2. [Technology Stack](#technology-stack)
3. [API Reference](#api-reference)
4. [Business Rules](#business-rules)
5. [Architecture and Design Decisions](#architecture-and-design-decisions)
6. [Database Design](#database-design)
7. [Project Structure](#project-structure)
8. [Setup and Run (Windows)](#setup-and-run-windows)
9. [Testing and Test Report](#testing-and-test-report)
10. [TDD Workflow and Git History](#tdd-workflow-and-git-history)
11. [Screenshots](#screenshots)
12. [My AI Usage](#my-ai-usage)

---

## Features

### Authentication and Authorization

- User registration and login.
- JWT-based authentication.
- Password hashing using BCrypt.
- Role-based access control.
- Separate user and administrator permissions.

### Event Management

- View upcoming events.
- Search events by name, venue, and category.
- Filter events by date and price range.
- View event information and ticket availability.
- Administrators can create, update, and delete events.
- Administrators can add seats to existing events.
- Unique event codes.

### Ticket Booking

- Book tickets for available events.
- Select ticket quantities.
- Validate ticket quantities and seat availability.
- Prevent booking for events that have already started.
- Store booking price and booking timestamp.
- View personal booking history.
- Cancel eligible bookings.
- Restore available seats after cancellation.
- Prevent duplicate cancellations.

### User Interface

- React-based frontend.
- Responsive interface for desktop and mobile screens.
- Separate administrative interface.
- Form validation and user feedback.
- Protected routes based on authentication and user roles.

---

## Technology Stack

| Layer | Technology |
|---|---|
| Backend Language | Java |
| Backend Framework | Spring Boot 3.3.5 |
| Backend Libraries | Spring Web, Spring Data JPA, Spring Security |
| ORM | Hibernate |
| Authentication | JWT, BCrypt |
| Database | MySQL 8 |
| Database Migrations | Flyway |
| Build Tool | Maven |
| Frontend | React 18, JavaScript |
| Frontend Tooling | Vite |
| Styling | HTML5, CSS3, Tailwind CSS 3 |
| Backend Testing | JUnit 5, Mockito, Spring Boot Test |
| Frontend Testing | Vitest, React Testing Library |
| Backend Coverage | JaCoCo |

---

## API Reference

All endpoints except registration and login require a valid JWT:

`Authorization: Bearer <token>`

### Authentication

| Method | Endpoint | Purpose |
|---|---|---|
| POST | `/api/auth/register` | Register a new user |
| POST | `/api/auth/login` | Authenticate a user |

### Events

| Method | Endpoint | Access | Purpose |
|---|---|---|---|
| GET | `/api/events` | Authenticated | List upcoming events |
| GET | `/api/events/search` | Authenticated | Search and filter events |
| POST | `/api/events` | Admin | Create an event |
| PUT | `/api/events/{id}` | Admin | Update an event |
| DELETE | `/api/events/{id}` | Admin | Delete an event |
| POST | `/api/events/{id}/add-seats` | Admin | Add available seats |

### Bookings

| Method | Endpoint | Access | Purpose |
|---|---|---|---|
| POST | `/api/events/{id}/book` | Authenticated | Book tickets |
| GET | `/api/bookings/me` | Authenticated | View personal bookings |
| POST | `/api/bookings/{id}/cancel` | Booking owner | Cancel a booking |

### Example: Create an Event

`POST /api/events`

```json
{
  "eventCode": "ROCK-2027",
  "name": "Rock Night Live",
  "venue": "City Arena",
  "category": "concert",
  "eventDateTime": "2027-03-01T18:30:00Z",
  "ticketPrice": 1499.00,
  "seatsAvailable": 200
}
```

### Example: Book Tickets

`POST /api/events/{id}/book`

```json
{
  "tickets": 2
}
```

### Event Search

`GET /api/events/search` supports optional search parameters:

- `name`
- `venue`
- `category`
- `from`
- `to`
- `minPrice`
- `maxPrice`

Example:

```text
/api/events/search?category=concert&minPrice=500
```

Date filters use ISO-8601 timestamps.

### HTTP Status Codes

| Status | Meaning |
|---|---|
| 200 | Request successful |
| 201 | Resource created |
| 204 | Resource deleted |
| 400 | Invalid request |
| 401 | Authentication required or invalid |
| 403 | Insufficient permissions |
| 404 | Resource not found |
| 409 | Conflict with current application state |

---

## Business Rules

| Rule | Implementation |
|---|---|
| Unique event code | Service validation and database unique constraint |
| Valid ticket quantity | Ticket quantity must be a whole number greater than or equal to one |
| Seat availability | Booking cannot exceed available seats |
| No past-event booking | Events that have started cannot be booked |
| Booking record | Stores user, event, ticket count, total price, booking timestamp, and status |
| Cancellation ownership | Only the booking owner can cancel |
| Cancellation deadline | Cancellation is allowed only before the event starts |
| Duplicate cancellation | Already-cancelled bookings cannot be cancelled again |
| Seat restoration | Cancelled tickets are returned to available seats |

Booking status values include `CONFIRMED` and `CANCELLED`.

---

## Architecture and Design Decisions

The backend follows a layered architecture:

```text
React Frontend
      |
      | HTTP Requests + JWT
      v
Spring Boot REST API
      |
      v
Controller Layer
      |
      v
Service Layer
      |
      v
Repository Layer
      |
      v
MySQL Database
```

### Controller Layer

Handles HTTP requests, request validation, and API responses.

### Service Layer

Contains business logic, including event management, booking validation, cancellation, and seat management.

### Repository Layer

Uses Spring Data JPA to interact with the MySQL database.

### Entity and DTO Layers

Entities represent database records. DTOs are used to transfer request and response data between the frontend and backend.

### Security

Spring Security and JWT protect application endpoints. Role-based authorization restricts administrative operations.

### Important Design Decisions

**1. Layered architecture**

Separating controllers, services, and repositories makes responsibilities easier to understand, test, and maintain.

**2. Seat reservation**

Seat availability is updated using a guarded database operation so a booking cannot reserve more seats than are available.

**3. Concurrent booking protection**

Database-level reservation logic helps prevent overselling when multiple booking requests happen concurrently.

**4. Cancellation safety**

The cancellation workflow uses database locking to prevent concurrent cancellation requests from restoring seats more than once.

**5. Database migrations**

Flyway manages schema changes through versioned SQL migration files.

**6. Money representation**

Ticket prices and booking totals use decimal-based database and Java types rather than floating-point calculations.

**7. Consistent error handling**

A centralized exception-handling approach provides consistent API error responses.

**8. Frontend organization**

The React application separates pages, reusable components, authentication state, and API communication.

---

## Database Design

The application uses MySQL with three main entities.

### Users

Stores user account information.

- ID
- Name
- Email
- Password hash
- Role

### Events

Stores event information.

- ID
- Event code
- Name
- Venue
- Category
- Event date and time
- Ticket price
- Available seats

### Bookings

Stores ticket booking information.

- ID
- User ID
- Event ID
- Ticket quantity
- Total price
- Booking timestamp
- Booking status

### Relationships

```text
Users
  |
  | One user can have multiple bookings
  |
  v
Bookings
  ^
  |
  | One event can have multiple bookings
  |
Events
```

Flyway migrations:

- `V1__create_users.sql`
- `V2__create_events.sql`
- `V3__create_bookings.sql`

Database migrations are maintained under:

`backend/src/main/resources/db/migration/`

---

## Project Structure

```text
event-ticket-booking/
│
├── backend/
│   ├── src/
│   │   ├── main/
│   │   │   ├── java/
│   │   │   └── resources/
│   │   │       └── db/migration/
│   │   └── test/
│   └── pom.xml
│
├── frontend/
│   ├── src/
│   │   ├── components/
│   │   ├── pages/
│   │   ├── context/
│   │   └── test/
│   ├── package.json
│   └── vite.config.js
│
├── docs/
│   ├── screenshots/
│   └── test-report/
│
├── prompts/
│   ├── README.md
│   └── AI_USAGE.md
│
├── tools/
│   └── generate-test-report.cmd
│
└── README.md
```

---

## Setup and Run (Windows)

### Prerequisites

Install the following:

| Tool | Recommended Version |
|---|---|
| Java JDK | 21 |
| Maven | 3.9 or later |
| Node.js | 18 or later |
| MySQL Server | 8 |
| Git | Latest available version |

Verify installations:

```cmd
java -version
mvn -version
node -version
npm -version
git --version
```

### 1. Clone the Repository

```cmd
git clone <YOUR_GITHUB_REPOSITORY_URL>
cd event-ticket-booking
```

### 2. Create MySQL Databases

Open MySQL and execute:

```sql
CREATE DATABASE event_ticket_booking_tdd;
CREATE DATABASE event_ticket_booking_tdd_test;
```

The first database is used by the application. The second is used for backend testing.

Flyway creates and updates the database tables automatically.

### 3. Configure Database Environment Variables

Open CMD from the project directory.

Configure the application database:

```cmd
set "DB_URL=jdbc:mysql://localhost:3306/event_ticket_booking_tdd?connectionTimeZone=UTC&forceConnectionTimeZoneToSession=true"
```

Configure the test database:

```cmd
set "TEST_DB_URL=jdbc:mysql://localhost:3306/event_ticket_booking_tdd_test?connectionTimeZone=UTC&forceConnectionTimeZoneToSession=true"
```

Set your MySQL password for the current CMD session:

```cmd
set "DB_PASSWORD=YOUR_MYSQL_PASSWORD"
```

Use your own MySQL credentials. Do not commit passwords or other secrets to Git.

### 4. Start the Backend

```cmd
cd backend
mvn spring-boot:run
```

The backend runs at:

`http://localhost:8080`

### 5. Start the Frontend

Open a second CMD window:

```cmd
cd frontend
npm install
npm run dev
```

Open the local URL displayed by Vite, usually:

`http://localhost:5173`

The frontend communicates with the Spring Boot backend.

### 6. Administrator Configuration

The application supports administrator creation through its startup seeding configuration.

Configure the administrator credentials using the actual `app.admin.*` properties in the backend configuration. Use your own credentials rather than committing production passwords.

---

## Testing and Test Report

Testing is performed at both backend and frontend levels.

### Backend Tests

From the `backend` directory:

```cmd
mvn clean test
```

Backend tests cover:

- User registration and login.
- JWT authentication.
- Administrator seeding.
- Event creation and management.
- Event search and filtering.
- Ticket booking.
- Seat availability.
- Booking cancellation.
- Validation and business rules.
- Database integration.

Backend coverage reports are generated using JaCoCo.

### Frontend Tests

From the `frontend` directory:

```cmd
npm test
```

Generate frontend coverage:

```cmd
npm run test:coverage
```

Frontend tests cover:

- API client behavior.
- Utility functions.
- Event components.
- Booking components.
- Authentication and route guards.
- Application pages.
- Administrative functionality.

### Verified Test Results

The staged project successfully completed the following test runs:

| Test Suite | Tests Passed | Failures |
|---|---:|---:|
| Backend | 116 | 0 |
| Frontend | 71 | 0 |
| **Total** | **187** | **0** |

Backend result:

```text
Tests run: 116
Failures: 0
Errors: 0
Skipped: 0

BUILD SUCCESS
```

Frontend result:

```text
Test Files: 12 passed (12)
Tests:      71 passed (71)
```

These results represent the successful test runs performed during development.

### Test Report Generation

The project includes a report generation script:

```text
tools/generate-test-report.cmd
```

Run it from the project root after configuring the required database environment variables.

Generated reports are stored in:

```text
docs/test-report/
```

---

## TDD Workflow and Git History

The project uses a staged development workflow based on the Red-Green-Refactor approach.

### Red

Tests are introduced to describe the expected behavior of a feature. The tests are run to identify missing functionality or failing behavior.

### Green

Implementation files are introduced to satisfy the corresponding requirements and make the tests pass.

### Refactor

Existing code is improved while keeping the test suite passing.

### Development Stages

The staged workflow covers:

1. Project skeleton and configuration.
2. Authentication and JWT.
3. Administrator seeding.
4. Event management.
5. Event searching.
6. Ticket booking.
7. Booking history and cancellation.
8. Backend refactoring.
9. Frontend setup.
10. Frontend logic and components.
11. Frontend pages and administration.
12. Documentation and test reports.

The Git history contains separate test and implementation commits for the staged features, together with AI co-author attribution where applicable.

**Development process disclosure:** The initial project implementation and staged TDD kit were supplied in a ZIP generated with Claude assistance. I then worked through the stages in the repository, ran the tests, reviewed the code, investigated errors, and verified the resulting application. The staged Git history documents this workflow; it should not be interpreted as proof that every original test and implementation was independently created from scratch.

---

## Screenshots

The following screenshots show the application's interface and main functionality.

### Authentication

![Login](docs/screenshots/01-login.png)

![Registration](docs/screenshots/02-register.png)

### Events

![Events Dashboard](docs/screenshots/03-events-dashboard.png)

![Event Search](docs/screenshots/04-event-search.png)

![Book Tickets](docs/screenshots/05-book-dialog.png)

### Bookings

![My Bookings](docs/screenshots/06-my-bookings.png)

### Administration

![Admin Events](docs/screenshots/07-admin-events.png)

![Add Seats](docs/screenshots/08-add-seats.png)

### Responsive Design

![Mobile View](docs/screenshots/09-mobile-view.png)

---

## My AI Usage

Two AI tools were used during this project: **Claude (Anthropic)** and **ChatGPT (OpenAI)**.

### 1. Claude

Claude was used during the initial development of the project.

It assisted with generating the initial application structure, backend and frontend implementation, test files, configuration, and staged TDD development kit. The initial project was provided as a ZIP file.

I used this project as the starting point for the subsequent development workflow. I reviewed the files, worked through the staged steps, executed tests, and investigated issues encountered during setup and execution.

### 2. ChatGPT

ChatGPT was used as a development guide during the subsequent workflow.

Its assistance included:

- Understanding and executing the staged TDD workflow.
- Configuring Java, Maven, MySQL, and the development environment.
- Troubleshooting compilation errors and test failures.
- Understanding test output and verifying backend and frontend test runs.
- Reviewing project documentation.
- Organizing screenshots and preparing the final submission.

### 3. Impact on My Workflow

Using AI tools accelerated the initial development process and provided guidance during implementation and testing.

Claude provided the initial application and development structure, while ChatGPT helped me work through the staged workflow and resolve environment and testing issues.

This also gave me an opportunity to study the relationship between test cases, implementation, and application behavior. I ran the available tests and reviewed the application to improve my understanding of the code.

AI assistance was useful for reducing setup and troubleshooting time, but I remained responsible for reviewing the project, running the application, verifying test results, and understanding the implementation.

Additional AI usage documentation is available in [`prompts/AI_USAGE.md`](prompts/AI_USAGE.md).

---

## Submission

The repository can be shared through GitHub or submitted as a Git bundle if required.

To create a Git bundle containing committed repository history:

```cmd
git bundle create event-ticket-booking.bundle --all
```

Verify the bundle:

```cmd
git bundle verify event-ticket-booking.bundle
```

Before submission, ensure that all required project files, screenshots, test reports, and documentation are included.