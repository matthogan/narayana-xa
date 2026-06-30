# Narayana XA Demo

Plain Spring Framework 6.2.18 project using Narayana JTA to coordinate one XA transaction across two PostgreSQL databases.
Spring wiring is defined in `src/main/resources/application-context.xml`.

## Database setup

Create two PostgreSQL databases, enable prepared transactions, then run `schema.sql`:

```bash
createdb narayana_demo_one
createdb narayana_demo_two
psql postgres -f schema.sql
```

PostgreSQL XA requires `max_prepared_transactions` to be greater than zero. If it is still set to the default `0`, set it in `postgresql.conf` or with `ALTER SYSTEM`, then restart PostgreSQL.

The app reads connection settings from environment variables, with local defaults in `src/main/resources/application.properties`.

## Run

```bash
./mvnw test
./mvnw compile exec:java
```

Open `http://localhost:8080`.

Useful environment variables:

```bash
export DB_ONE_HOST=localhost
export DB_ONE_PORT=5432
export DB_ONE_NAME=narayana_demo_one
export DB_ONE_USER=postgres
export DB_ONE_PASSWORD=postgres

export DB_TWO_HOST=localhost
export DB_TWO_PORT=5432
export DB_TWO_NAME=narayana_demo_two
export DB_TWO_USER=postgres
export DB_TWO_PASSWORD=postgres
```
