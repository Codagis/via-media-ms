package com.br.backend.viamedia.commons.entity;

import jakarta.persistence.Column;
import jakarta.persistence.MappedSuperclass;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Version;
import lombok.Getter;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

/**
 * Superclasse das entidades alteráveis: regista a criação e a última alteração (em UTC, com a precisão
 * de microssegundos do PostgreSQL) e aplica bloqueio otimista pela coluna {@code version}.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Getter
@MappedSuperclass
public abstract class AuditableEntity extends BaseEntity {

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

	@Version
	@Column(name = "version", nullable = false)
	private long version;

	@PrePersist
	void stampCreation() {
		Instant now = Instant.now().truncatedTo(ChronoUnit.MICROS);
		this.createdAt = now;
		this.updatedAt = now;
	}

	@PreUpdate
	void stampUpdate() {
		this.updatedAt = Instant.now().truncatedTo(ChronoUnit.MICROS);
	}

}
