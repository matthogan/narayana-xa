# Narayana XA Demo

Plain Spring Framework 6.2.18 project using Agroal and Narayana JTA to coordinate one XA transaction across two Oracle databases or services.
Spring wiring is XML-based and defined in `src/main/resources/application-context.xml`.
The application is packaged as a WAR for Tomcat 10.1.

## Database setup

Create or choose two Oracle services/databases and an application schema/user named `DEMO` in each one, then run the relevant section of `schema.sql` against each service.

Example SQL*Plus connections:

```bash
sqlplus demo/<password>@//localhost:1521/narayana_demo_one
sqlplus demo/<password>@//localhost:1521/narayana_demo_two
```

Oracle XA may require additional database privileges for the application user, depending on your Oracle version and environment. If XA recovery or transaction start fails, check Oracle XA permissions such as access to `DBMS_XA` and the pending transaction recovery views.

Tomcat database settings are defined as JNDI environment entries in `src/main/webapp/META-INF/context.xml`.
`WEB-INF/web.xml` also includes matching fallback `env-entry-value`s so the names are always bound.
Edit `context.xml`, or move the same `<Environment>` entries to Tomcat `server.xml`, before packaging if your Oracle JDBC URLs or credentials differ.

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

Tomcat hosts the database connection settings as JNDI environment entries. Spring XML reads those entries and creates two Agroal pools backed by Oracle `OracleXADataSource`.

The custom `NarayanaXaDataSource` wrapper has been removed. Agroal owns the pooled datasources and uses `io.agroal.narayana.NarayanaTransactionIntegration` to enlist connections with Narayana.
