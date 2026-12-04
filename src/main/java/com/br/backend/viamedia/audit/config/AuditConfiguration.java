package com.br.backend.viamedia.audit.config;

import jakarta.persistence.EntityManagerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.orm.jpa.JpaTransactionManager;

/**
 * Regista o gestor de transações com contexto de auditoria no lugar do gestor JPA por omissão do Spring
 * Boot, para que todas as transações da aplicação fiquem atribuídas a quem as executa.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Configuration(proxyBeanMethods = false)
public class AuditConfiguration {

	@Bean
	JpaTransactionManager transactionManager(EntityManagerFactory entityManagerFactory) {
		return new AuditingTransactionManager(entityManagerFactory);
	}

}
