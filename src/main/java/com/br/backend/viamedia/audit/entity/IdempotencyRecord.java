package com.br.backend.viamedia.audit.entity;

import com.br.backend.viamedia.commons.entity.CreatedEntity;
import com.br.backend.viamedia.commons.validation.DomainGuard;
import com.br.backend.viamedia.commons.vo.Sha256Digest;
import jakarta.persistence.AttributeOverride;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Immutable;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

/**
 * Resposta guardada de um pedido feito com o cabeçalho {@code Idempotency-Key} (pagamentos, reservas):
 * repetir o pedido devolve a mesma resposta em vez de o executar duas vezes. A mesma chave com outro
 * corpo de pedido é recusada.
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
		name = "idempotency_record",
		uniqueConstraints = @UniqueConstraint(name = "uq_idempotency_record", columnNames = { "user_id", "idempotency_key" }),
		indexes = @Index(name = "ix_idempotency_record_expires", columnList = "expires_at"))
public class IdempotencyRecord extends CreatedEntity {

	private static final int MINIMUM_STATUS = 100;

	private static final int MAXIMUM_STATUS = 599;

	@Column(name = "idempotency_key", nullable = false, length = 100)
	private String idempotencyKey;

	@Column(name = "user_id", nullable = false)
	private UUID userId;

	@Embedded
	@AttributeOverride(name = "value", column = @Column(name = "request_hash", nullable = false, length = 64))
	private Sha256Digest requestHash;

	@Column(name = "response_status", nullable = false)
	private short responseStatus;

	@JdbcTypeCode(SqlTypes.JSON)
	@Column(name = "response_body", columnDefinition = "jsonb")
	private String responseBody;

	@Column(name = "expires_at", nullable = false)
	private Instant expiresAt;

	public IdempotencyRecord(String idempotencyKey, UUID userId, Sha256Digest requestHash, int responseStatus, String responseBody, Duration timeToLive) {
		this.idempotencyKey = DomainGuard.maxLength(idempotencyKey, 100, "A chave de idempotência");
		this.userId = DomainGuard.notNull(userId, "A pessoa");
		this.requestHash = DomainGuard.notNull(requestHash, "O hash do pedido");
		DomainGuard.require(responseStatus >= MINIMUM_STATUS && responseStatus <= MAXIMUM_STATUS, "O estado HTTP é inválido.");
		this.responseStatus = (short) responseStatus;
		this.responseBody = responseBody;
		this.expiresAt = Instant.now().plus(DomainGuard.notNull(timeToLive, "A validade"));
	}

	public boolean matches(Sha256Digest candidate) {
		return requestHash.equals(candidate);
	}

	public boolean isExpired() {
		return Instant.now().isAfter(expiresAt);
	}

}
