# Narayana XA Demo

Plain Spring Framework 6.2.18 project using Narayana JTA to coordinate one XA transaction across two PostgreSQL databases.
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

The Tomcat datasource resources are defined in `src/main/webapp/META-INF/context.xml`.
Edit that file before packaging if your PostgreSQL host, port, database names, or credentials differ.

The WAR includes the PostgreSQL JDBC driver. If you move the resources from the webapp context file into Tomcat `server.xml` or a global context file, put the PostgreSQL driver JAR in `$CATALINA_BASE/lib` so Tomcat can instantiate `org.postgresql.xa.PGXADataSource`.

## Build and deploy

```bash
./mvnw test
./mvnw package
```

Copy `target/narayana-xa-demo.war` to Tomcat 10.1 `webapps/`, then open:

```text
http://localhost:8080/narayana-xa-demo/
```

## XA datasource wiring

Tomcat hosts the two `PGXADataSource` objects as JNDI resources. Spring looks them up and passes them to `NarayanaXaDataSource`, which enlists each `XAResource` with the active Narayana transaction.

The custom wrapper is still required for this simple Tomcat setup because Tomcat 10.1 does not automatically enlist ordinary JNDI datasource resources in Narayana JTA transactions. Removing the wrapper would require replacing this with a Tomcat-compatible JTA-aware datasource/pooling integration.
