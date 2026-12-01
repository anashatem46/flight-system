# Flight Booking System

A learning-focused **microservices-based Flight Booking System** built with the **Java Spring ecosystem**.

The project is built from scratch to understand each layer, pattern, and architectural decision. It takes inspiration
from the original [flight-system project](https://github.com/sweelam/flight-system).

---

## Run with Docker Compose

Open the repository root with Docker running. For a fresh setup, use OpenSSL to generate a local `.env` file.
If you already have a PostgreSQL volume, keep the database username and password it was initialized with.

```sh
if [ ! -e .env ]; then
  {
    printf 'DB_USERNAME=flight_app\n'
    printf 'DB_PASSWORD=%s\n' "$(openssl rand -hex 24)"
    printf 'INTERNAL_SERVICE_TOKEN=%s\n' "$(openssl rand -hex 32)"
    printf 'JWT_SECRET_KEY=%s\n' "$(openssl rand -base64 32)"
  } > .env
fi

docker compose up -d --build
docker compose ps -a
```

The gateway is available at `http://localhost:8080`. PostgreSQL listens on `127.0.0.1:5332` for local database tools.
The `db-init` container creates `flight_user_db` and `flight_search_db` when needed and then exits with code `0`.
Flyway initializes each service's schema on startup.

```sh
curl -fsS http://localhost:8080/actuator/health
```

The gateway health response includes `"status":"UP"`. Allow the downstream services time to start before trying
their routes. Use `docker compose logs --tail=100 gateway search booking` to inspect startup or routing errors.
If flight search returns `500` and the gateway logs show a connection to `localhost:8086`, run
`docker compose up -d --build` to update the gateway image and load the Compose route.

Stop the stack with `docker compose down`. The named PostgreSQL volume retains the data between runs.

---

## Test the API

Send requests through `http://localhost:8080`.

| Method | Endpoint | Authentication |
|--------|----------|----------------|
| `GET` | `/actuator/health` | Public |
| `GET` | `/api/v1/flights/search` | Public |
| `POST` | `/api/v1/auth/register` | Public |
| `POST` | `/api/v1/auth/login` | Public |
| `GET` | `/api/v1/users` | Bearer token |
| `GET` | `/api/v1/bookings` | Bearer token |
| `GET` | `/api/v1/bookings/{id}` | Bearer token |
| `POST` | `/api/v1/bookings` | Bearer token |

### Search for flights

Pass the airport codes in `departureAirport` and `arrivalAirport`. Search interprets `departureDate` in UTC and expects
`YYYY-MM-DD` format. The seed data includes flights `MS101` and `MS102` from Cairo to Dubai on June 1, 2026.

```sh
curl -fsS 'http://localhost:8080/api/v1/flights/search?departureAirport=CAI&arrivalAirport=DXB&departureDate=2026-06-01'
```

### Sign in and list bookings

Register a local test account once, then sign in to get an `accessToken`.

```sh
curl -fsS http://localhost:8080/api/v1/auth/register \
  -H 'Content-Type: application/json' \
  -d '{"username":"flight_demo","email":"flight-demo@example.com","password":"local-demo-password"}'

curl -fsS http://localhost:8080/api/v1/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"email":"flight-demo@example.com","password":"local-demo-password"}'
```

Set `ACCESS_TOKEN` to the `accessToken` value returned by login.

```sh
ACCESS_TOKEN='paste-access-token-here'
curl -fsS http://localhost:8080/api/v1/bookings \
  -H "Authorization: Bearer $ACCESS_TOKEN"
```

The booking endpoint returns `[]` when there are no bookings.

---

## Tech Stack

- Java 25
- Spring Boot 4 and Spring Cloud Gateway
- Spring Data JPA / Hibernate
- PostgreSQL
- Flyway
- Lombok
- MapStruct
- Spring Security / JWT
- Docker / Docker Compose

---

## System Architecture

Five Spring Boot services run on the Compose network. The gateway routes client requests and validates JWTs for
protected endpoints. Booking, user, and search each own a database on the same PostgreSQL instance.

```mermaid
flowchart LR
    Client[Client]
    Gateway[flight-gateway-service<br/>Port 8080]
    Auth[flight-auth-service<br/>Port 8085]
    User[flight-user-service<br/>Port 8082]
    Booking[flight-booking-service<br/>Port 8081]
    Search[flight-search-service<br/>Port 8086]
    UserDb[(flight_user_db)]
    BookingDb[(postgres)]
    SearchDb[(flight_search_db)]

    Client --> Gateway
    Gateway -->|Auth API| Auth
    Gateway -->|User API| User
    Gateway -->|Booking API| Booking
    Gateway -->|Search API| Search
    Auth -->|X-Internal-Token| User
    User --> UserDb
    Booking --> BookingDb
    Search --> SearchDb
```

---

## Services

| Service | Compose name | Container port | Responsibility |
|---------|--------------|----------------|----------------|
| `flight-gateway-service` | `gateway` | 8080 | Client entry point, request routing, JWT validation |
| `flight-auth-service` | `auth` | 8085 | Registration, login, password hashing, JWT signing |
| `flight-user-service` | `user` | 8082 | User profiles, account creation, auth lookups |
| `flight-booking-service` | `booking` | 8081 | Booking management |
| `flight-search-service` | `search` | 8086 | Search scheduled flights by route and departure date |

Asynchronous booking notifications are planned.

---

## Auth Request Flow

The auth service delegates user persistence and lookup to the user service through protected internal endpoints.
Both services share `INTERNAL_SERVICE_TOKEN` for the `X-Internal-Token` header. The auth service signs JWTs with
`JWT_SECRET_KEY`, and the gateway uses the same Base64-encoded key to validate them.

```mermaid
sequenceDiagram
    participant Client
    participant Gateway as flight-gateway-service
    participant Auth as flight-auth-service
    participant User as flight-user-service
    participant UserDb as User DB

    Client->>Gateway: POST /api/v1/auth/register
    Gateway->>Auth: Forward registration
    Auth->>Auth: Hash password
    Auth->>User: POST /api/v1/users/internal<br/>X-Internal-Token
    User->>User: Validate internal token
    User->>UserDb: Save user with password hash and role
    User-->>Auth: User created
    Auth->>User: GET /api/v1/users/internal/by-email<br/>X-Internal-Token
    User->>UserDb: Find user auth data
    User-->>Auth: UserAuthResponse
    Auth->>Auth: Generate JWT
    Auth-->>Gateway: AuthResponse
    Gateway-->>Client: AuthResponse

    Client->>Gateway: POST /api/v1/auth/login
    Gateway->>Auth: Forward login
    Auth->>User: GET /api/v1/users/internal/by-email<br/>X-Internal-Token
    User-->>Auth: UserAuthResponse
    Auth->>Auth: Validate password
    Auth->>User: Fetch user details for JWT claims
    User-->>Auth: UserAuthResponse
    Auth->>Auth: Generate JWT
    Auth-->>Gateway: AuthResponse
    Gateway-->>Client: AuthResponse
```

---

## Project Structure

```text
flight-system
├── flight-auth-service
├── flight-booking-service
├── flight-gateway-service
├── flight-search-service
├── flight-user-service
├── docker
│   └── init-databases.sql
├── docs
└── docker-compose.yml
```

The user service uses this Java package layout.

```text
src/main/java/org/learnjava/flightsystem/user
├── api
├── dto
├── entity
├── exceptions
├── mapper
├── repo
├── service
└── FlightUserServiceApplication.java
```

This project is still under active development.
