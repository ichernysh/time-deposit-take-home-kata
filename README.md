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
- Each eligible monthly update adds one month of interest to the balance:
  `balance × annualRate / 12`. The service allows one application per deposit per calendar month,
  based on the request's as-of date.
- The interest is **rounded to 2 decimal places with half-up rounding** — in the Java reference
  `new BigDecimal(interest).setScale(2, RoundingMode.HALF_UP)` — and then added to the balance.
- No plan earns anything while **age ≤ 30 days**.
- When a run calculates interest greater than zero for a deposit, the calculator **records the
  as-of date in `lastInterestAppliedDate`**. The service uses this date to skip the deposit if it
  has already received interest in the same calendar month.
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

The Java service uses Spring Boot, a file-backed H2 database, and Swagger UI. From the repository
root, run:

```sh
cd java
mvn spring-boot:run
```

Open [Swagger UI](http://localhost:8080/swagger-ui.html) to try the two API endpoints. Deposit
retrieval uses an ID cursor and returns at most 500 deposits per request:

```text
GET http://localhost:8080/api/time-deposits?afterId=0&limit=100
POST http://localhost:8080/api/time-deposits/update-balances?asOfDate=2024-02-15
```

Omit `asOfDate` to use today's date; a future date is rejected with 400, and so is a `limit` outside 1–500. If another update holds the lock past `app.update.lock-timeout-ms`, the request returns 409. Follow the returned `nextAfterId` to retrieve the next page;
a null value means there are no more deposits. The local database is stored under `java/data/`.
Balance updates use Spring Data JPA keyset queries to read eligible deposits in configurable
20,000-row pages. Changed entities are persisted through Hibernate JDBC batching, configured at
100 statements per batch; the application does not use handwritten native SQL for balance updates.
A database lock is held for the transaction to prevent concurrent requests from applying interest
at the same time.
At every local startup, the local-profile seeder clears existing withdrawals and deposits, then
fills the database to 1,000,000 deposits in 1,000-row batches. This resets local balances and data.
For a shared database, set `SPRING_PROFILES_ACTIVE=shared` as well as
`DATABASE_URL` and the standard `SPRING_DATASOURCE_USERNAME` /
`SPRING_DATASOURCE_PASSWORD` environment variables; this disables the local seeder. Run the
tests with `mvn clean test` from the `java/` directory.
