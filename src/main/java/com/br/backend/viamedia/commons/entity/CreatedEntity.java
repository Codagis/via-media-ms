package com.br.backend.viamedia.commons.entity;

import jakarta.persistence.Column;
import jakarta.persistence.MappedSuperclass;
import jakarta.persistence.PrePersist;
import lombok.Getter;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

/**
 * Superclasse dos registos só de inserção (históricos, eventos, mensagens): guardam apenas o instante
 * de criação e nunca são alterados depois de gravados.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Getter
@MappedSuperclass
public abstract class CreatedEntity extends BaseEntity {

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	@PrePersist
	void stampCreation() {
		this.createdAt = Instant.now().truncatedTo(ChronoUnit.MICROS);
	}

}
