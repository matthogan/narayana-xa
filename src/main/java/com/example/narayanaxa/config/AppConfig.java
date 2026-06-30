package com.example.narayanaxa.config;

import com.arjuna.ats.jta.TransactionManager;
import com.example.narayanaxa.db.NarayanaXaDataSource;
import jakarta.transaction.UserTransaction;
import javax.sql.DataSource;
import javax.sql.XADataSource;
import org.postgresql.xa.PGXADataSource;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.PropertySource;
import org.springframework.context.support.PropertySourcesPlaceholderConfigurer;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import org.springframework.transaction.jta.JtaTransactionManager;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;

@Configuration
@EnableWebMvc
@EnableTransactionManagement
@ComponentScan("com.example.narayanaxa")
@PropertySource("classpath:application.properties")
public class AppConfig {

    @Bean
    public static PropertySourcesPlaceholderConfigurer propertySourcesPlaceholderConfigurer() {
        return new PropertySourcesPlaceholderConfigurer();
    }

    @Bean
    public jakarta.transaction.TransactionManager narayanaTransactionManager() {
        return TransactionManager.transactionManager();
    }

    @Bean
    public UserTransaction narayanaUserTransaction() {
        return com.arjuna.ats.jta.UserTransaction.userTransaction();
    }

    @Bean
    public PlatformTransactionManager transactionManager(
            UserTransaction userTransaction,
            jakarta.transaction.TransactionManager transactionManager) {
        return new JtaTransactionManager(userTransaction, transactionManager);
    }

    @Bean
    public XADataSource databaseOneXaDataSource(
            @Value("${app.db.one.host}") String host,
            @Value("${app.db.one.port}") int port,
            @Value("${app.db.one.name}") String databaseName,
            @Value("${app.db.one.user}") String user,
            @Value("${app.db.one.password}") String password) {
        return postgresqlXaDataSource(host, port, databaseName, user, password);
    }

    @Bean
    public XADataSource databaseTwoXaDataSource(
            @Value("${app.db.two.host}") String host,
            @Value("${app.db.two.port}") int port,
            @Value("${app.db.two.name}") String databaseName,
            @Value("${app.db.two.user}") String user,
            @Value("${app.db.two.password}") String password) {
        return postgresqlXaDataSource(host, port, databaseName, user, password);
    }

    @Bean
    public DataSource databaseOneDataSource(
            @Qualifier("databaseOneXaDataSource") XADataSource xaDataSource,
            jakarta.transaction.TransactionManager transactionManager) {
        return new NarayanaXaDataSource("databaseOne", xaDataSource, transactionManager);
    }

    @Bean
    public DataSource databaseTwoDataSource(
            @Qualifier("databaseTwoXaDataSource") XADataSource xaDataSource,
            jakarta.transaction.TransactionManager transactionManager) {
        return new NarayanaXaDataSource("databaseTwo", xaDataSource, transactionManager);
    }

    @Bean
    public JdbcTemplate databaseOneJdbcTemplate(@Qualifier("databaseOneDataSource") DataSource dataSource) {
        return new JdbcTemplate(dataSource);
    }

    @Bean
    public JdbcTemplate databaseTwoJdbcTemplate(@Qualifier("databaseTwoDataSource") DataSource dataSource) {
        return new JdbcTemplate(dataSource);
    }

    private PGXADataSource postgresqlXaDataSource(
            String host,
            int port,
            String databaseName,
            String user,
            String password) {
        PGXADataSource dataSource = new PGXADataSource();
        dataSource.setServerNames(new String[] {host});
        dataSource.setPortNumbers(new int[] {port});
        dataSource.setDatabaseName(databaseName);
        dataSource.setUser(user);
        dataSource.setPassword(password);
        return dataSource;
    }
}
