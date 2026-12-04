package com.br.backend.viamedia.audit.config;

import com.br.backend.viamedia.audit.context.AuditActor;
import com.br.backend.viamedia.commons.web.RequestCorrelationFilter;
import jakarta.persistence.EntityManagerFactory;
import org.hibernate.Session;
import org.slf4j.MDC;
import org.springframework.orm.jpa.EntityManagerHolder;
import org.springframework.orm.jpa.JpaTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.Objects;

/**
 * Gestor de transações JPA que, no início de cada transação, passa à base de dados quem está a agir e o
 * id do pedido HTTP (variáveis {@code app.*} locais à transação). Os gatilhos de auditoria usam esses
 * valores para atribuir cada INSERT, UPDATE e DELETE à pessoa e ao pedido que o causou.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
public class AuditingTransactionManager extends JpaTransactionManager {

	private static final String BIND_AUDIT_CONTEXT = "select set_config('app.actor_id', ?, true), set_config('app.actor_name', ?, true), set_config('app.request_id', ?, true)";

	public AuditingTransactionManager(EntityManagerFactory entityManagerFactory) {
		super(entityManagerFactory);
	}

	@Override
	protected void doBegin(Object transaction, TransactionDefinition definition) {
		super.doBegin(transaction, definition);
		EntityManagerHolder holder = (EntityManagerHolder) TransactionSynchronizationManager.getResource(obtainEntityManagerFactory());
		holder.getEntityManager().unwrap(Session.class).doWork(this::bindAuditContext);
	}

	private void bindAuditContext(Connection connection) throws SQLException {
		AuditActor actor = AuditActor.current();
		try (PreparedStatement statement = connection.prepareStatement(BIND_AUDIT_CONTEXT)) {
			statement.setString(1, actor.idText());
			statement.setString(2, actor.nameText());
			statement.setString(3, Objects.requireNonNullElse(MDC.get(RequestCorrelationFilter.REQUEST_ID), ""));
			statement.execute();
		}
	}

}
