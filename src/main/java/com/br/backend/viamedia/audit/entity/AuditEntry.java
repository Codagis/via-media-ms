package com.br.backend.viamedia.audit.entity;

import com.br.backend.viamedia.commons.validation.DomainGuard;
import com.br.backend.viamedia.commons.vo.Sha256Digest;
import jakarta.persistence.AttributeOverride;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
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

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HexFormat;
import java.util.Objects;
import java.util.UUID;

/**
 * Entrada do registo de auditoria encadeado por hash: cada entrada guarda o hash da anterior e o seu
 * próprio hash é calculado sobre o conteúdo, pelo que alterar ou apagar uma entrada quebra a cadeia.
 * A base de dados recusa UPDATE, DELETE e TRUNCATE nesta tabela.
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
		name = "audit_entry",
		indexes = {
				@Index(name = "ix_audit_entry_occurred", columnList = "occurred_at DESC"),
				@Index(name = "ix_audit_entry_actor", columnList = "actor_id, occurred_at DESC"),
				@Index(name = "ix_audit_entry_resource", columnList = "resource, occurred_at DESC")
		})
public class AuditEntry {

	public static final Sha256Digest GENESIS_HASH = Sha256Digest.of("0".repeat(64));

	private static final String SEPARATOR = "|";

	private static final AuditEntry GENESIS = genesis();

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "id", nullable = false, updatable = false)
	private Long id;

	@Column(name = "occurred_at", nullable = false)
	private Instant occurredAt;

	@Column(name = "actor_id")
	private UUID actorId;

	@Column(name = "actor", nullable = false, length = 150)
	private String actor;

	@Column(name = "action", nullable = false, length = 100)
	private String action;

	@Column(name = "resource", nullable = false, length = 200)
	private String resource;

	@JdbcTypeCode(SqlTypes.JSON)
	@Column(name = "before_state", columnDefinition = "jsonb")
	private String beforeState;

	@JdbcTypeCode(SqlTypes.JSON)
	@Column(name = "after_state", columnDefinition = "jsonb")
	private String afterState;

	@Column(name = "ip", length = 45)
	private String ip;

	@Column(name = "trace_id", length = 64)
	private String traceId;

	@Embedded
	@AttributeOverride(name = "value", column = @Column(name = "prev_hash", nullable = false, length = 64))
	private Sha256Digest previousHash;

	@Embedded
	@AttributeOverride(name = "value", column = @Column(name = "hash", nullable = false, unique = true, length = 64))
	private Sha256Digest hash;

	private AuditEntry(UUID actorId, String actor, String action, String resource, Sha256Digest previousHash) {
		this.occurredAt = Instant.now().truncatedTo(ChronoUnit.MICROS);
		this.actorId = actorId;
		this.actor = DomainGuard.maxLength(actor, 150, "O autor");
		this.action = DomainGuard.maxLength(action, 100, "A ação");
		this.resource = DomainGuard.maxLength(resource, 200, "O recurso");
		this.previousHash = DomainGuard.notNull(previousHash, "O hash anterior");
	}

	public static AuditEntry chain(AuditEntry previous, UUID actorId, String actor, String action, String resource) {
		Sha256Digest previousHash = Objects.requireNonNullElse(previous, GENESIS).hash;
		return new AuditEntry(actorId, actor, action, resource, previousHash);
	}

	private static AuditEntry genesis() {
		AuditEntry genesis = new AuditEntry();
		genesis.hash = GENESIS_HASH;
		return genesis;
	}

	public AuditEntry withStates(String beforeState, String afterState) {
		this.beforeState = beforeState;
		this.afterState = afterState;
		return this;
	}

	public AuditEntry withOrigin(String ip, String traceId) {
		this.ip = DomainGuard.optionalMaxLength(ip, 45, "O IP");
		this.traceId = DomainGuard.optionalMaxLength(traceId, 64, "O trace id");
		return this;
	}

	public AuditEntry seal() {
		this.hash = Sha256Digest.of(digest(canonicalContent()));
		return this;
	}

	public boolean isIntact() {
		return hash != null && hash.equals(Sha256Digest.of(digest(canonicalContent())));
	}

	private String canonicalContent() {
		return String.join(SEPARATOR, previousHash.value(), occurredAt.toString(), Objects.toString(actorId, ""), actor, action, resource,
				Objects.toString(beforeState, ""), Objects.toString(afterState, ""));
	}

	private static String digest(String content) {
		try {
			MessageDigest sha256 = MessageDigest.getInstance("SHA-256");
			return HexFormat.of().formatHex(sha256.digest(content.getBytes(StandardCharsets.UTF_8)));
		}
		catch (NoSuchAlgorithmException exception) {
			throw new IllegalStateException("SHA-256 indisponível na JVM.", exception);
		}
	}

}
