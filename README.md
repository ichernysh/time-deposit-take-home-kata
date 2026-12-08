# Time Deposit Refactoring Kata - Take-Home Assignment

## Background

At XA Bank, a junior developer implemented the domain logic for a time deposit (savings)
product. The calculation **works correctly and is running in production**. What is missing is
everything around it: there is no API and no persistence.

Your job is to build that missing layer around the existing calculator.

The existing `TimeDepositCalculator.updateBalance` method is **functioning correctly** in
production; keep its behaviour unchanged.

The starter projects in this repository are that developer's original code, and **the code is
the source of truth**. The description below is here to help you understand what it does — if
the words and the code ever disagree, the code wins.

## Starters

The same calculator is provided in five languages. **Pick exactly ONE** and build your solution
in it.

| Folder | Language | Build / test |
|--------|----------|--------------|
| `java/` | Java | `mvn test` |
| `kotlin/` | Kotlin | `mvn test` |
| `c#/` | C# | `dotnet test c#/time-deposit-kata-net.sln` |
| `python/` | Python | `python3 -m unittest` (run from `python/`) |
| `typescript/` | TypeScript | `yarn test` (this starts Jest in watch mode — press `q` to quit) |

Prerequisites: JDK 17 for `java/` and `kotlin/` (run `mvn` from inside those folders), .NET 9 for
`c#/`, Node 16+ for `typescript/`, Python 3 for `python/`.

Java is the reference implementation. If a port of the calculator ever disagrees with the Java
numbers, **Java defines what is correct**.

## Existing behaviour (what the code does)

`TimeDepositCalculator.updateBalance` takes the list of time deposits and an as-of date, and
updates each deposit's balance in place.

All rates are **annual**. The plan rules are:

| Plan type (`planType`) | Annual rate | Earns interest when |
|------------------------|-------------|---------------------|
| `basic` | 1% | age > 30 days |
| `student` | 3% | 30 < age < 366 days |
| `premium` | 5% | age > 45 days |
| anything else | — | never |

- **Age** is the number of whole days between a deposit's `openedDate` and the as-of date.
- Each call adds one month of interest to the balance: `balance × annualRate / 12`.
- The interest is **rounded to 2 decimal places with half-up rounding** — in the Java reference
  `new BigDecimal(interest).setScale(2, RoundingMode.HALF_UP)` — and then added to the balance.
- No plan earns anything while **age ≤ 30 days**.
- When a run calculates interest greater than zero for a deposit, the calculator **records the
  as-of date in `lastInterestAppliedDate`**. It never reads that field back.
- **Unknown `planType` values earn nothing.**

The test files shipped with the starters are placeholders: they construct a deposit and assert
nothing about its balance.

## What you must build

1. **A REST API with exactly two endpoints:**
   - retrieve all time deposits;
   - update the balances of all time deposits. This endpoint accepts an **optional date
     parameter that defaults to today**.
   - OpenAPI/Swagger documentation (and any health endpoint) does **not** count towards the
     "exactly two".
2. **Persistence:** store the time deposits in a database. Seeding that database with your own
   data is your job and is **not** an endpoint.
3. **The retrieval endpoint returns each deposit as** `id`, `planType`, `balance`, `openedDate`,
   `lastInterestAppliedDate`, `withdrawals`.
4. **Tables:**

   `timeDeposits`

   | Column | Type |
   |--------|------|
   | `id` | Integer (primary key) |
   | `planType` | String (required) |
   | `openedDate` | Date (required) |
   | `lastInterestAppliedDate` | Date (nullable) |
   | `balance` | Decimal (required) |

   `withdrawals`

   | Column | Type |
   |--------|------|
   | `id` | Integer (primary key) |
   | `timeDepositId` | Integer (foreign key, required) |
   | `amount` | Decimal (required) |
   | `date` | Date (required) |

## Constraints and limitations

- The existing calculation **results must be preserved** — the same inputs must produce the same
  balances. Prove it with tests that assert **literal expected values**; do not re-implement the
  calculation in the test code.
- Handling invalid input, unknown plan types, or exceptions is **not required**.
- A **single currency** is assumed.
- The design must be **extensible** to accommodate future complexity in interest calculation.
- Some details are deliberately left out of the brief — see the Assumptions section below.

## Code quality

- Adhere to SOLID principles, design patterns and clean-code practices where applicable.
- Use any tools, frameworks or libraries you find suitable.
- Preferred stack:
  - Use an OpenAPI Swagger contract.
  - Embrace Hexagonal Architecture.
  - Follow atomic commit practices.
  - Utilise testcontainers.

## AI-assisted development

Set up and use an AI harness or agent workflow throughout the exercise, and document it in
`AI_USAGE.md`. `AI_USAGE.md` must contain:

- the agent setup — a single agent or multiple agents, and briefly what the setup is / what each
  agent does;
- the model(s) you used;
- the cost — approximate subscription or API spend, tokens if known.

## Assumptions

Record your assumptions in `ASSUMPTIONS.md`. Some details are left out of this brief on purpose:
for each one you notice, write a line or two — what was unclear, what you assumed, and why.
Assumptions belong only in `ASSUMPTIONS.md`.

## Submission

- Provide clear instructions on how to trigger the endpoints using the Swagger contract.
- **Do not** create a pull request or a new branch in the ikigai-digital repository. Fork the
  repository into your own public GitHub repository and develop the solution there.
- Email the link to your public GitHub repository.
- The final solution must include **exactly two API endpoints**.
- Include `ASSUMPTIONS.md` (see above).
- Include `AI_USAGE.md` (see above).
- Include tests that show your work did not change the existing calculator's results. Assert
  literal expected values; do not re-implement the calculation in the test code.

## Java implementation

### Run

```sh
cd java
mvn spring-boot:run
```

The app starts on port 8080 with a local file-backed H2 database under `java/data/`. The first
start seeds it with sample deposits; later starts keep existing data. Delete `java/data/` to start
over. See `ASSUMPTIONS.md`.

To try the update on a large table, seed 1,000,000 deposits into a fresh database:

```sh
rm -rf data
mvn spring-boot:run -Dspring-boot.run.arguments=--app.seed.target-deposit-count=1000000
```

To use PostgreSQL instead, set `SPRING_PROFILES_ACTIVE=shared`, `DATABASE_URL`,
`SPRING_DATASOURCE_USERNAME` and `SPRING_DATASOURCE_PASSWORD`.

### Trigger the endpoints with Swagger

1. Open [Swagger UI](http://localhost:8080/swagger-ui.html). The OpenAPI contract is served at
   [`/v3/api-docs`](http://localhost:8080/v3/api-docs).
2. **Retrieve deposits:** expand `GET /api/time-deposits`, click **Try it out**, optionally set
   `afterId` and `limit`, then **Execute**. Pass the returned `nextAfterId` as `afterId` to get the
   next page; `null` means the last page.
3. **Update balances:** expand `POST /api/time-deposits/update-balances`, click **Try it out**,
   optionally set `asOfDate` (ISO date, defaults to today), then **Execute**. A successful update
   returns `204 No Content`.

The same calls with curl:

```sh
curl "http://localhost:8080/api/time-deposits?limit=100"
curl -X POST "http://localhost:8080/api/time-deposits/update-balances?asOfDate=2024-02-15"
```

### Tests

```sh
cd java
mvn test
```

`TimeDepositCalculatorTest` asserts literal balances for the original calculator rules.
`TimeDepositApiIntegrationTest` runs the API against in-memory H2.
`TimeDepositPostgresIntegrationTest` runs against PostgreSQL in Testcontainers and needs a running
Docker daemon; it is skipped when Docker is unavailable.

### Structure

Hexagonal layout under `java/src/main/java/org/ikigaidigital`:

| Package | Role |
|---------|------|
| root (`TimeDeposit`, `TimeDepositCalculator`) and `interest` | Domain: the original calculator, with one `InterestPolicy` per plan. Each policy decides eligibility and the monthly amount; the calculator keeps the shared rounding. Add a plan by implementing `InterestPolicy` and listing it in `InterestPolicies.defaults()`, the single registry used by the app and the tests. |
| `application` | Use cases (`port.in`), outbound ports (`port.out`), read models (`model`) and `TimeDepositService`, which also resolves "today" from an injected `Clock`. |
| `adapter.in.web` | REST controller and response DTOs. |
| `adapter.out.persistence` | JPA entities, repositories, the persistence adapter, the database update lock and the local seeder. |
| `config` | Spring wiring for the framework-free domain and the `Clock`. |
