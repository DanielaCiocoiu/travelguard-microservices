package com.travelguard.repository;

import org.hibernate.resource.jdbc.spi.StatementInspector;

import java.util.concurrent.atomic.AtomicInteger;

/**
 * Hibernate trece fiecare instrucțiune SQL prin StatementInspector înainte s-o trimită la DB.
 * O numărăm și o lăsăm neschimbată. Înregistrat prin proprietatea
 * hibernate.session_factory.statement_inspector (Hibernate creează instanța după numele clasei,
 * de aceea contorul e static).
 */
public class SqlStatementCounter implements StatementInspector {

    private static final AtomicInteger COUNT = new AtomicInteger();

    @Override
    public String inspect(String sql) {
        COUNT.incrementAndGet();
        return sql;
    }

    public static void reset() {
        COUNT.set(0);
    }

    public static int count() {
        return COUNT.get();
    }
}
