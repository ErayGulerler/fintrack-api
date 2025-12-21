# FinTrack API

REST API for personal finance tracking — manage accounts, record transactions, set budgets and see where your money goes.

Built this as a way to practice Spring Boot, JPA and JWT auth end-to-end. The idea is a backend that could power a budgeting app like YNAB or Wallet.

## Tech Stack

- Java 17, Spring Boot 3.2
- Spring Security with JWT (jjwt 0.12)
- Spring Data JPA + Hibernate + MySQL
- JUnit 5 + Mockito for tests, JaCoCo for coverage
- Docker + Docker Compose
- GitHub Actions CI
- Swagger / OpenAPI 3

## What it does

- **Auth** — register, login, get JWT token. All other endpoints require the token.
- **Accounts** — CRUD for financial accounts (checking, savings, credit card, cash, investment). Each user can have multiple accounts.
- **Transactions** — record income/expenses with automatic balance updates. Paginated listing, date-range filtering. Deleting a transaction reverses the balance change.
- **Dashboard** — single endpoint that returns current month summary: total balance, income vs expenses, savings rate, recent transactions. Designed for a frontend dashboard view.
- **Budgets** — set spending limits per category with tracking (entity + repo ready, endpoints coming soon).

## Running it

### With Docker (easiest)
```bash
docker-compose up --build
```
API at `http://localhost:8080`, Swagger UI at `http://localhost:8080/swagger-ui.html`

### Without Docker
You need Java 17+ and MySQL running on port 3306.
```bash
# create the database (or let Spring auto-create it)
mysql -u root -p -e "CREATE DATABASE fintrack;"

mvn clean install
mvn spring-boot:run
```

### Tests only
```bash
mvn clean verify
```
Uses H2 in-memory database so no MySQL needed for tests.
Coverage report: `target/site/jacoco/index.html`

## API Quick Start

```bash
# register
curl -X POST http://localhost:8080/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{"username":"jan","email":"jan@mail.pl","password":"haslo12345"}'

# login (grab the token from response)
TOKEN=$(curl -s -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"jan","password":"haslo12345"}' | python3 -c "import sys,json; print(json.load(sys.stdin)['token'])")

# create account
curl -X POST http://localhost:8080/api/accounts \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"name":"Konto glowne","type":"CHECKING","currency":"PLN"}'

# add an expense
curl -X POST http://localhost:8080/api/transactions \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"amount":89.99,"type":"EXPENSE","description":"Zakupy Biedronka","accountId":1}'

# check dashboard
curl http://localhost:8080/api/dashboard \
  -H "Authorization: Bearer $TOKEN"
```

## Project Structure

```
src/main/java/com/fintrack/
├── config/          Security config, OpenAPI config
├── controller/      REST endpoints
├── dto/             Request/Response objects
│   ├── request/
│   └── response/
├── entity/          JPA entities (User, Account, Transaction, Category, Budget)
├── exception/       Custom exceptions + global error handler
├── repository/      Spring Data JPA repositories
├── security/        JWT filter, token util, UserDetailsService
└── service/         Business logic (interfaces + implementations)
```

## Things I'd improve

- [ ] Add proper 401 handling for bad login (currently returns 500)
- [ ] Transfer between accounts (entity supports it, service doesn't yet)
- [ ] Budget endpoints (entity and repo are done)
- [ ] Category seeding on first launch
- [ ] Pagination metadata in response headers
- [ ] Rate limiting on auth endpoints

## License

MIT
