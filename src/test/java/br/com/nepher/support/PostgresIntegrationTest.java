package br.com.nepher.support;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

/**
 * Base para testes de integração com PostgreSQL real (nunca H2 — PM §45). Um contêiner por JVM,
 * reaproveitado pelas classes de teste; as migrações Flyway rodam na subida do contexto.
 *
 * <p>Usa a mesma imagem PostGIS do compose (ADR-004).
 */
@SpringBootTest
@ActiveProfiles("test")
public abstract class PostgresIntegrationTest {

    private static final DockerImageName IMAGE =
            DockerImageName.parse("postgis/postgis:16-3.5").asCompatibleSubstituteFor("postgres");

    @ServiceConnection
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer(IMAGE);

    static {
        POSTGRES.start();
    }
}
