package com.example.narayanaxa.config;

import io.agroal.api.AgroalDataSource;
import io.agroal.api.configuration.supplier.AgroalDataSourceConfigurationSupplier;
import io.agroal.api.security.NamePrincipal;
import io.agroal.api.security.SimplePassword;
import io.agroal.narayana.NarayanaTransactionIntegration;
import jakarta.transaction.TransactionManager;
import jakarta.transaction.TransactionSynchronizationRegistry;
import java.sql.SQLException;
import javax.sql.DataSource;
import org.postgresql.xa.PGXADataSource;
import org.springframework.beans.factory.DisposableBean;
import org.springframework.beans.factory.FactoryBean;
import org.springframework.beans.factory.InitializingBean;

public class AgroalDataSourceFactoryBean implements FactoryBean<DataSource>, InitializingBean, DisposableBean {

    private String name;
    private String host;
    private int port;
    private String databaseName;
    private String user;
    private String password;
    private int minSize;
    private int maxSize = 10;
    private TransactionManager transactionManager;
    private TransactionSynchronizationRegistry transactionSynchronizationRegistry;
    private AgroalDataSource dataSource;

    @Override
    public void afterPropertiesSet() throws SQLException {
        NarayanaTransactionIntegration transactionIntegration = new NarayanaTransactionIntegration(
                transactionManager,
                transactionSynchronizationRegistry,
                name);

        AgroalDataSourceConfigurationSupplier configuration = new AgroalDataSourceConfigurationSupplier()
                .connectionPoolConfiguration(pool -> pool
                        .minSize(minSize)
                        .maxSize(maxSize)
                        .transactionIntegration(transactionIntegration)
                        .connectionFactoryConfiguration(factory -> factory
                                .autoCommit(false)
                                .connectionProviderClass(PGXADataSource.class)
                                .principal(new NamePrincipal(user))
                                .credential(new SimplePassword(password))
                                .xaProperty("serverName", host)
                                .xaProperty("portNumber", Integer.toString(port))
                                .xaProperty("databaseName", databaseName)));

        dataSource = AgroalDataSource.from(configuration);
    }

    @Override
    public DataSource getObject() {
        return dataSource;
    }

    @Override
    public Class<?> getObjectType() {
        return DataSource.class;
    }

    @Override
    public boolean isSingleton() {
        return true;
    }

    @Override
    public void destroy() {
        if (dataSource != null) {
            dataSource.close();
        }
    }

    public void setName(String name) {
        this.name = name;
    }

    public void setHost(String host) {
        this.host = host;
    }

    public void setPort(int port) {
        this.port = port;
    }

    public void setDatabaseName(String databaseName) {
        this.databaseName = databaseName;
    }

    public void setUser(String user) {
        this.user = user;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public void setMinSize(int minSize) {
        this.minSize = minSize;
    }

    public void setMaxSize(int maxSize) {
        this.maxSize = maxSize;
    }

    public void setTransactionManager(TransactionManager transactionManager) {
        this.transactionManager = transactionManager;
    }

    public void setTransactionSynchronizationRegistry(
            TransactionSynchronizationRegistry transactionSynchronizationRegistry) {
        this.transactionSynchronizationRegistry = transactionSynchronizationRegistry;
    }
}
