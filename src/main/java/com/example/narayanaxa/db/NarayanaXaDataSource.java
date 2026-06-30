package com.example.narayanaxa.db;

import jakarta.transaction.RollbackException;
import jakarta.transaction.Status;
import jakarta.transaction.Synchronization;
import jakarta.transaction.SystemException;
import jakarta.transaction.Transaction;
import jakarta.transaction.TransactionManager;
import java.io.PrintWriter;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.SQLFeatureNotSupportedException;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.logging.Logger;
import javax.sql.DataSource;
import javax.sql.XAConnection;
import javax.sql.XADataSource;
import javax.transaction.xa.XAResource;

public final class NarayanaXaDataSource implements DataSource {

    private final String name;
    private final XADataSource xaDataSource;
    private final TransactionManager transactionManager;
    private final Map<Transaction, TransactionalConnection> transactionConnections = new IdentityHashMap<>();

    public NarayanaXaDataSource(String name, XADataSource xaDataSource, TransactionManager transactionManager) {
        this.name = name;
        this.xaDataSource = xaDataSource;
        this.transactionManager = transactionManager;
    }

    @Override
    public Connection getConnection() throws SQLException {
        Transaction transaction = currentTransaction();
        if (transaction == null) {
            return nonTransactionalConnection(xaDataSource.getXAConnection());
        }
        return connectionFor(transaction, null, null);
    }

    @Override
    public Connection getConnection(String username, String password) throws SQLException {
        Transaction transaction = currentTransaction();
        if (transaction == null) {
            return nonTransactionalConnection(xaDataSource.getXAConnection(username, password));
        }
        return connectionFor(transaction, username, password);
    }

    @Override
    public PrintWriter getLogWriter() throws SQLException {
        return xaDataSource.getLogWriter();
    }

    @Override
    public void setLogWriter(PrintWriter out) throws SQLException {
        xaDataSource.setLogWriter(out);
    }

    @Override
    public void setLoginTimeout(int seconds) throws SQLException {
        xaDataSource.setLoginTimeout(seconds);
    }

    @Override
    public int getLoginTimeout() throws SQLException {
        return xaDataSource.getLoginTimeout();
    }

    @Override
    public Logger getParentLogger() throws SQLFeatureNotSupportedException {
        return xaDataSource.getParentLogger();
    }

    @Override
    public <T> T unwrap(Class<T> iface) throws SQLException {
        if (iface.isInstance(this)) {
            return iface.cast(this);
        }
        if (iface.isInstance(xaDataSource)) {
            return iface.cast(xaDataSource);
        }
        throw new SQLException("DataSource cannot unwrap to " + iface.getName());
    }

    @Override
    public boolean isWrapperFor(Class<?> iface) {
        return iface.isInstance(this) || iface.isInstance(xaDataSource);
    }

    private Transaction currentTransaction() throws SQLException {
        try {
            Transaction transaction = transactionManager.getTransaction();
            if (transaction == null || transaction.getStatus() == Status.STATUS_NO_TRANSACTION) {
                return null;
            }
            return transaction;
        } catch (SystemException ex) {
            throw new SQLException("Could not inspect current JTA transaction", ex);
        }
    }

    private Connection connectionFor(Transaction transaction, String username, String password) throws SQLException {
        synchronized (transactionConnections) {
            TransactionalConnection existing = transactionConnections.get(transaction);
            if (existing != null) {
                return existing.proxy();
            }

            XAConnection xaConnection = null;
            try {
                xaConnection = username == null
                        ? xaDataSource.getXAConnection()
                        : xaDataSource.getXAConnection(username, password);
                XAResource xaResource = xaConnection.getXAResource();
                if (!transaction.enlistResource(xaResource)) {
                    throw new SQLException("Transaction manager declined XA resource " + name);
                }

                TransactionalConnection transactionalConnection = new TransactionalConnection(
                        name,
                        xaConnection,
                        xaResource,
                        xaConnection.getConnection());
                transactionConnections.put(transaction, transactionalConnection);
                transaction.registerSynchronization(new CleanupSynchronization(transaction, transactionalConnection));
                return transactionalConnection.proxy();
            } catch (RollbackException | SystemException ex) {
                closeQuietly(xaConnection);
                throw new SQLException("Could not enlist XA resource " + name, ex);
            }
        }
    }

    private Connection nonTransactionalConnection(XAConnection xaConnection) throws SQLException {
        try {
            InvocationHandler handler = new NonTransactionalConnectionInvocationHandler(
                    xaConnection,
                    xaConnection.getConnection());
            return (Connection) Proxy.newProxyInstance(
                    Connection.class.getClassLoader(),
                    new Class<?>[] {Connection.class},
                    handler);
        } catch (SQLException ex) {
            closeQuietly(xaConnection);
            throw ex;
        }
    }

    private void cleanup(Transaction transaction, TransactionalConnection transactionalConnection) {
        synchronized (transactionConnections) {
            transactionConnections.remove(transaction);
        }
        transactionalConnection.close();
    }

    private static void closeQuietly(XAConnection xaConnection) {
        if (xaConnection == null) {
            return;
        }
        try {
            xaConnection.close();
        } catch (SQLException ignored) {
        }
    }

    private final class CleanupSynchronization implements Synchronization {
        private final Transaction transaction;
        private final TransactionalConnection transactionalConnection;

        private CleanupSynchronization(Transaction transaction, TransactionalConnection transactionalConnection) {
            this.transaction = transaction;
            this.transactionalConnection = transactionalConnection;
        }

        @Override
        public void beforeCompletion() {
            try {
                transaction.delistResource(transactionalConnection.xaResource(), XAResource.TMSUCCESS);
            } catch (IllegalStateException | SystemException ex) {
                throw new IllegalStateException("Could not delist XA resource " + name, ex);
            }
        }

        @Override
        public void afterCompletion(int status) {
            cleanup(transaction, transactionalConnection);
        }
    }

    private record TransactionalConnection(
            String name,
            XAConnection xaConnection,
            XAResource xaResource,
            Connection physicalConnection) {

        private Connection proxy() {
            InvocationHandler handler = new ManagedConnectionInvocationHandler(name, physicalConnection);
            return (Connection) Proxy.newProxyInstance(
                    Connection.class.getClassLoader(),
                    new Class<?>[] {Connection.class},
                    handler);
        }

        private void close() {
            try {
                physicalConnection.close();
            } catch (SQLException ignored) {
            }
            try {
                xaConnection.close();
            } catch (SQLException ignored) {
            }
        }
    }

    private record ManagedConnectionInvocationHandler(String name, Connection delegate) implements InvocationHandler {

        @Override
        public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
            try {
                return switch (method.getName()) {
                    case "close" -> null;
                    case "commit", "rollback" -> throw new SQLException(
                            "Connection " + name + " is managed by the active JTA transaction");
                    case "setAutoCommit" -> handleSetAutoCommit(args);
                    case "unwrap" -> handleUnwrap(args);
                    case "isWrapperFor" -> ((Class<?>) args[0]).isInstance(delegate);
                    case "toString" -> "JTA-managed connection proxy for " + name;
                    default -> method.invoke(delegate, args);
                };
            } catch (InvocationTargetException ex) {
                throw ex.getTargetException();
            }
        }

        private Object handleSetAutoCommit(Object[] args) throws SQLException {
            if (Boolean.TRUE.equals(args[0])) {
                throw new SQLException("Connection " + name + " is managed by the active JTA transaction");
            }
            delegate.setAutoCommit(false);
            return null;
        }

        private Object handleUnwrap(Object[] args) throws SQLException {
            Class<?> target = (Class<?>) args[0];
            if (target.isInstance(delegate)) {
                return target.cast(delegate);
            }
            throw new SQLException("Connection cannot unwrap to " + target.getName());
        }
    }

    private record NonTransactionalConnectionInvocationHandler(
            XAConnection xaConnection,
            Connection delegate) implements InvocationHandler {

        @Override
        public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
            try {
                return switch (method.getName()) {
                    case "close" -> {
                        try {
                            delegate.close();
                        } finally {
                            xaConnection.close();
                        }
                        yield null;
                    }
                    case "unwrap" -> handleUnwrap(args);
                    case "isWrapperFor" -> ((Class<?>) args[0]).isInstance(delegate);
                    default -> method.invoke(delegate, args);
                };
            } catch (InvocationTargetException ex) {
                throw ex.getTargetException();
            }
        }

        private Object handleUnwrap(Object[] args) throws SQLException {
            Class<?> target = (Class<?>) args[0];
            if (target.isInstance(delegate)) {
                return target.cast(delegate);
            }
            throw new SQLException("Connection cannot unwrap to " + target.getName());
        }
    }
}
