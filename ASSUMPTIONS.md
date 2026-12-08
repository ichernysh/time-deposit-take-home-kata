# Assumptions

- Deposit retrieval uses an ID cursor (`afterId`) and a bounded `limit`; the response includes `deposits` and `nextAfterId`. The default limit is 100 and the maximum is 500.
- Balance updates are synchronous and run in one database transaction. Spring Data JPA keyset queries select deposits older than 30 days in `(openedDate, id)` batches of 20,000 by default. Changed entities are persisted through Hibernate JDBC batches of 100 statements. The page size is configurable with `app.update.batch-size`; bounded pages limit memory while a failure rolls the full update back.
- Update requests are serialized by a pessimistic lock on the lowest-ID deposit row. All app instances must use the same relational database for this lock to coordinate them. A second request waits, then runs after the first finishes.
- The app uses a local file-backed H2 database by default. `DATABASE_URL` can point to a shared database; the matching JDBC driver and `SPRING_DATASOURCE_USERNAME` / `SPRING_DATASOURCE_PASSWORD` must be configured for that database.
- Database balances and withdrawal amounts use `DECIMAL(19,2)`, based on the single-currency, two-decimal interest behavior.
- The local profile clears withdrawals and deposits at every application startup, then inserts the three sample deposits and fills the table to the configured target of 1,000,000 rows in 1,000-row JDBC batches. Shared profiles do not run the local seeder.
- `lastInterestAppliedDate` is the per-deposit idempotency marker. A deposit is selected only when this date is null or before the first day of the requested calendar month, so it receives interest at most once per month. A later intentional rerun requires an explicit marker reset.
