package com.br.backend.viamedia.audit;

import com.br.backend.viamedia.audit.entity.ChangeLogEntry;
import com.br.backend.viamedia.audit.enums.ChangeOperation;
import com.br.backend.viamedia.commons.vo.Money;
import com.br.backend.viamedia.commons.web.RequestCorrelationFilter;
import com.br.backend.viamedia.plan.entity.ServicePlan;
import com.br.backend.viamedia.plan.enums.PlanFeature;
import com.br.backend.viamedia.support.PostgresTestSupport;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Testes da auditoria automática: confirmam que todas as tabelas têm os gatilhos, que cada criação,
 * alteração e remoção fica registada com quem agiu e o pedido HTTP, que só as colunas alteradas são
 * guardadas e que o histórico não pode ser alterado.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@SpringBootTest
class ChangeAuditTests extends PostgresTestSupport {

	private static final UUID ACTOR = UUID.fromString("01938a4e-7c00-7000-8000-000000000001");

	private static final String REQUEST = "req-change-audit";

	@Autowired
	TransactionTemplate transactions;

	@Autowired
	EntityManager entityManager;

	@Autowired
	JdbcTemplate jdbc;

	@AfterEach
	void clearContext() {
		SecurityContextHolder.clearContext();
		MDC.clear();
	}

	@Test
	void everyTableIsAudited() {
		Integer unaudited = jdbc.queryForObject("""
				select count(*) from pg_class c join pg_namespace n on n.oid = c.relnamespace
				where n.nspname = current_schema() and c.relkind in ('r', 'p')
				  and c.relname not in ('audit_change_log', 'audit_entry', 'flyway_schema_history')
				  and not exists (select 1 from pg_trigger t where t.tgrelid = c.oid and t.tgname = 'trg_audit_change')
				""", Integer.class);
		Integer audited = jdbc.queryForObject("select count(*) from pg_trigger where tgname = 'trg_audit_change'", Integer.class);
		assertThat(unaudited).isZero();
		assertThat(audited).isGreaterThan(50);
	}

	@Test
	void recordsInsertUpdateAndDeleteWithActorAndRequest() {
		SecurityContextHolder.getContext().setAuthentication(new TestingAuthenticationToken(ACTOR.toString(), null, "ROLE_PLATFORM_ADMIN"));
		MDC.put(RequestCorrelationFilter.REQUEST_ID, REQUEST);

		UUID planId = transactions.execute(status -> {
			ServicePlan plan = new ServicePlan("Plano auditado", "Plano criado pelo teste de auditoria", Money.euros("10"), Set.of(PlanFeature.KM_TRACKING));
			entityManager.persist(plan);
			return plan.getId();
		});
		transactions.executeWithoutResult(status -> entityManager.find(ServicePlan.class, planId).archive());
		transactions.executeWithoutResult(status -> entityManager.remove(entityManager.find(ServicePlan.class, planId)));

		List<ChangeLogEntry> entries = transactions.execute(status -> entityManager
				.createQuery("from ChangeLogEntry where tableName = 'service_plan' and rowId = :rowId order by id", ChangeLogEntry.class)
				.setParameter("rowId", planId.toString())
				.getResultList());

		assertThat(entries).extracting(ChangeLogEntry::getOperation).containsExactly(ChangeOperation.INSERT, ChangeOperation.UPDATE, ChangeOperation.DELETE);
		assertThat(entries).allSatisfy(entry -> {
			assertThat(entry.getActorId()).isEqualTo(ACTOR);
			assertThat(entry.getRequestId()).isEqualTo(REQUEST);
		});
		assertThat(entries.get(1).changedColumns()).contains("archived").doesNotContain("name", "description");
		assertThat(entries.get(1).getNewData()).contains("\"archived\": true").doesNotContain("Plano auditado");
	}

	@Test
	void changeLogIsAppendOnly() {
		transactions.executeWithoutResult(status -> {
			ServicePlan plan = new ServicePlan("Plano temporário", "Plano apagado logo a seguir", Money.euros("5"), Set.of());
			entityManager.persist(plan);
			entityManager.flush();
			entityManager.remove(plan);
		});
		assertThatThrownBy(() -> jdbc.update("delete from audit_change_log"))
				.isInstanceOf(DataIntegrityViolationException.class)
				.rootCause().hasMessageContaining("só de inserção");
	}

}
