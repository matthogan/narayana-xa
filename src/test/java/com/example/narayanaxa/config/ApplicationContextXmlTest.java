package com.example.narayanaxa.config;

import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.util.Hashtable;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import javax.naming.Binding;
import javax.naming.Context;
import javax.naming.Name;
import javax.naming.NameClassPair;
import javax.naming.NameParser;
import javax.naming.NamingEnumeration;
import javax.naming.NamingException;
import javax.naming.OperationNotSupportedException;
import javax.naming.spi.InitialContextFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.support.ClassPathXmlApplicationContext;

class ApplicationContextXmlTest {

    @BeforeEach
    void setUpJndi() {
        System.setProperty(Context.INITIAL_CONTEXT_FACTORY, MapInitialContextFactory.class.getName());
    }

    @AfterEach
    void clearJndi() {
        MapInitialContextFactory.clear();
        System.clearProperty(Context.INITIAL_CONTEXT_FACTORY);
    }

    @Test
    void loadsSpringXmlContextWithTomcatJndiEntries() {
        bindDatabase("databaseOne", "narayana_demo_one");
        bindDatabase("databaseTwo", "narayana_demo_two");

        try (ClassPathXmlApplicationContext context = new ClassPathXmlApplicationContext("application-context.xml")) {
            assertNotNull(context.getBean("databaseOneDataSource"));
            assertNotNull(context.getBean("databaseTwoDataSource"));
            assertNotNull(context.getBean("transactionManager"));
        }
    }

    private void bindDatabase(String prefix, String databaseName) {
        MapInitialContextFactory.bind("java:comp/env/" + prefix + "Host", "localhost");
        MapInitialContextFactory.bind("java:comp/env/" + prefix + "Port", 5432);
        MapInitialContextFactory.bind("java:comp/env/" + prefix + "Name", databaseName);
        MapInitialContextFactory.bind("java:comp/env/" + prefix + "User", "postgres");
        MapInitialContextFactory.bind("java:comp/env/" + prefix + "Password", "postgres");
    }

    public static final class MapInitialContextFactory implements InitialContextFactory {
        private static final Map<String, Object> BINDINGS = new ConcurrentHashMap<>();

        static void bind(String name, Object value) {
            BINDINGS.put(name, value);
        }

        static void clear() {
            BINDINGS.clear();
        }

        @Override
        public Context getInitialContext(Hashtable<?, ?> environment) {
            return new MapContext();
        }
    }

    private static final class MapContext implements Context {

        @Override
        public Object lookup(String name) throws NamingException {
            Object value = MapInitialContextFactory.BINDINGS.get(name);
            if (value == null) {
                throw new NamingException("No JNDI binding for " + name);
            }
            return value;
        }

        @Override
        public Object lookup(Name name) throws NamingException {
            return lookup(name.toString());
        }

        @Override
        public void close() {
        }

        @Override
        public String getNameInNamespace() {
            return "";
        }

        @Override
        public Hashtable<?, ?> getEnvironment() {
            return new Hashtable<>();
        }

        @Override
        public Object addToEnvironment(String propName, Object propVal) {
            return null;
        }

        @Override
        public Object removeFromEnvironment(String propName) {
            return null;
        }

        @Override
        public Object lookupLink(String name) throws NamingException {
            return lookup(name);
        }

        @Override
        public Object lookupLink(Name name) throws NamingException {
            return lookup(name);
        }

        @Override
        public void bind(Name name, Object obj) throws NamingException {
            unsupported();
        }

        @Override
        public void bind(String name, Object obj) throws NamingException {
            unsupported();
        }

        @Override
        public void rebind(Name name, Object obj) throws NamingException {
            unsupported();
        }

        @Override
        public void rebind(String name, Object obj) throws NamingException {
            unsupported();
        }

        @Override
        public void unbind(Name name) throws NamingException {
            unsupported();
        }

        @Override
        public void unbind(String name) throws NamingException {
            unsupported();
        }

        @Override
        public void rename(Name oldName, Name newName) throws NamingException {
            unsupported();
        }

        @Override
        public void rename(String oldName, String newName) throws NamingException {
            unsupported();
        }

        @Override
        public NamingEnumeration<NameClassPair> list(Name name) throws NamingException {
            unsupported();
            return null;
        }

        @Override
        public NamingEnumeration<NameClassPair> list(String name) throws NamingException {
            unsupported();
            return null;
        }

        @Override
        public NamingEnumeration<Binding> listBindings(Name name) throws NamingException {
            unsupported();
            return null;
        }

        @Override
        public NamingEnumeration<Binding> listBindings(String name) throws NamingException {
            unsupported();
            return null;
        }

        @Override
        public void destroySubcontext(Name name) throws NamingException {
            unsupported();
        }

        @Override
        public void destroySubcontext(String name) throws NamingException {
            unsupported();
        }

        @Override
        public Context createSubcontext(Name name) throws NamingException {
            unsupported();
            return null;
        }

        @Override
        public Context createSubcontext(String name) throws NamingException {
            unsupported();
            return null;
        }

        @Override
        public NameParser getNameParser(Name name) throws NamingException {
            unsupported();
            return null;
        }

        @Override
        public NameParser getNameParser(String name) throws NamingException {
            unsupported();
            return null;
        }

        @Override
        public Name composeName(Name name, Name prefix) throws NamingException {
            unsupported();
            return null;
        }

        @Override
        public String composeName(String name, String prefix) {
            return prefix + "/" + name;
        }

        private void unsupported() throws NamingException {
            throw new OperationNotSupportedException("Only lookup is supported");
        }
    }
}
