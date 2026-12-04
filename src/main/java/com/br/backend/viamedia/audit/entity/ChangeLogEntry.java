package com.br.backend.viamedia.audit.entity;

import com.br.backend.viamedia.audit.enums.ChangeOperation;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Immutable;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Entrada do histórico automático de alterações: uma linha por INSERT, UPDATE, DELETE ou TRUNCATE em
 * qualquer tabela, escrita pelos gatilhos da base de dados. Guarda a tabela, o registo, os dados antes e
 * depois (em UPDATE só as colunas alteradas), quem agiu, o pedido HTTP e a transação. É só de leitura na
 * aplicação e a base de dados recusa alterá-la ou apagá-la.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Getter
@Entity
@Immutable
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(
		name = "audit_change_log",
		indexes = {
				@Index(name = "ix_audit_change_log_row", columnList = "table_name, row_id, occurred_at DESC"),
				@Index(name = "ix_audit_change_log_actor", columnList = "actor_id, occurred_at DESC"),
				@Index(name = "ix_audit_change_log_request", columnList = "request_id"),
				@Index(name = "ix_audit_change_log_transaction", columnList = "transaction_id"),
				@Index(name = "ix_audit_change_log_occurred", columnList = "occurred_at")
		})
public class ChangeLogEntry {

	private static final String[] NO_COLUMNS = new String[0];

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "id", nullable = false, updatable = false)
	private Long id;

	@Column(name = "occurred_at", nullable = false)
	private Instant occurredAt;

	@Column(name = "table_name", nullable = false, length = 63)
	private String tableName;

	@Enumerated(EnumType.STRING)
	@Column(name = "operation", nullable = false, length = 8)
	private ChangeOperation operation;

	@Column(name = "row_id", length = 64)
	private String rowId;

	@JdbcTypeCode(SqlTypes.JSON)
	@Column(name = "old_data", columnDefinition = "jsonb")
	private String oldData;

	@JdbcTypeCode(SqlTypes.JSON)
	@Column(name = "new_data", columnDefinition = "jsonb")
	private String newData;

	@Getter(AccessLevel.NONE)
	@JdbcTypeCode(SqlTypes.ARRAY)
	@Column(name = "changed_columns", columnDefinition = "text[]")
	private String[] changedColumns;

	@Column(name = "actor_id")
	private UUID actorId;

	@Column(name = "actor_name", length = 150)
	private String actorName;

	@Column(name = "request_id", length = 64)
	private String requestId;

	@Column(name = "database_user", nullable = false, length = 63)
	private String databaseUser;

	@Column(name = "transaction_id", nullable = false)
	private Long transactionId;

	public List<String> changedColumns() {
		return List.of(Objects.requireNonNullElse(changedColumns, NO_COLUMNS));
	}

}
