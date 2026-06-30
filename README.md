# Narayana XA Demo

Plain Spring Framework 6.2.18 project using Agroal and Narayana JTA to coordinate one XA transaction across two PostgreSQL databases.
Spring wiring is XML-based and defined in `src/main/resources/application-context.xml`.
The application is packaged as a WAR for Tomcat 10.1.

## Database setup

Create two PostgreSQL databases, enable prepared transactions, then run `schema.sql`:

```bash
createdb narayana_demo_one
createdb narayana_demo_two
psql postgres -f schema.sql
```

PostgreSQL XA requires `max_prepared_transactions` to be greater than zero. If it is still set to the default `0`, set it in `postgresql.conf` or with `ALTER SYSTEM`, then restart PostgreSQL.

Tomcat database settings are defined as JNDI environment entries in `src/main/webapp/META-INF/context.xml`.
`WEB-INF/web.xml` also includes matching fallback `env-entry-value`s so the names are always bound.
Edit `context.xml`, or move the same `<Environment>` entries to Tomcat `server.xml`, before packaging if your PostgreSQL host, port, database names, or credentials differ.

## Build and deploy

```bash
./mvnw test
./mvnw package
```

Copy `target/narayana-xa-demo.war` to Tomcat 10.1 `webapps/`, then open:

```text
http://localhost:8080/narayana-xa-demo/
```

When changing `META-INF/context.xml`, stop Tomcat and remove any previously exploded
`webapps/narayana-xa-demo` directory before redeploying. If your Tomcat is configured
to copy context XML files, also update or remove
`conf/Catalina/localhost/narayana-xa-demo.xml`.

## XA datasource wiring

Tomcat hosts the database connection settings as JNDI environment entries. Spring XML reads those entries and creates two Agroal pools backed by PostgreSQL `PGXADataSource`.

The custom `NarayanaXaDataSource` wrapper has been removed. Agroal owns the pooled datasources and uses `io.agroal.narayana.NarayanaTransactionIntegration` to enlist connections with Narayana.
