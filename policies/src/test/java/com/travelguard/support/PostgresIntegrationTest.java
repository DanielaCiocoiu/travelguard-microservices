package com.travelguard.support;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.containers.PostgreSQLContainer;

/**
 * Baza pentru testele care ating DB-ul: PostgreSQL real, aceeasi versiune ca in docker-compose.yml.
 *
 * Un singur container pentru toata rularea, pornit in blocul static. Fara @Container: acela ar opri
 * containerul dupa prima clasa, iar contextele Spring din cache ar ramane cu un port mort.
 *
 * Starea se reseteaza inainte de fiecare test cu clean + migrate (schema + seed). Inainte o facea
 * @DirtiesContext, dar doar pentru ca H2 era in memorie: aici containerul supravietuieste contextului.
 */
public abstract class PostgresIntegrationTest {

    @ServiceConnection // Spring ia URL-ul, userul si parola direct din container
    protected static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:17-alpine");

    static {
        POSTGRES.start();
    }

    @BeforeEach
    protected void resetDatabase(@Autowired Flyway flyway) {
        flyway.clean();
        flyway.migrate();
    }
}
