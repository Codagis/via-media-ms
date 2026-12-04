package com.br.backend.viamedia.support;

import io.zonky.test.db.postgres.embedded.EmbeddedPostgres;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.io.IOException;
import java.io.UncheckedIOException;

/**
 * Base dos testes de integração com base de dados: sobe um PostgreSQL 17 real (binários embutidos, sem
 * Docker) uma única vez por JVM e liga-lhe a aplicação, para que as migrações e o mapeamento sejam
 * validados como em produção.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@ActiveProfiles("test")
public abstract class PostgresTestSupport {

	private static final EmbeddedPostgres POSTGRES = start();

	private static EmbeddedPostgres start() {
		try {
			EmbeddedPostgres postgres = EmbeddedPostgres.builder().start();
			Runtime.getRuntime().addShutdownHook(new Thread(() -> {
				try {
					postgres.close();
				}
				catch (IOException ignored) {
					Thread.currentThread().interrupt();
				}
			}));
			return postgres;
		}
		catch (IOException e) {
			throw new UncheckedIOException("Não foi possível iniciar o PostgreSQL embutido", e);
		}
	}

	@DynamicPropertySource
	static void datasource(DynamicPropertyRegistry registry) {
		registry.add("spring.datasource.url", () -> POSTGRES.getJdbcUrl("postgres", "postgres"));
		registry.add("spring.datasource.username", () -> "postgres");
		registry.add("spring.datasource.password", () -> "postgres");
	}

}
