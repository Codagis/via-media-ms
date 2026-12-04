package com.br.backend.viamedia;

import com.br.backend.viamedia.support.PostgresTestSupport;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * Teste de arranque: sobe a aplicação completa, aplica as migrações Flyway e valida o mapeamento JPA
 * contra o esquema real.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@SpringBootTest
class ViamediaApplicationTests extends PostgresTestSupport {

	@Test
	void contextLoads() {
	}

}
