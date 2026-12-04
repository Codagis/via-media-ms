package com.br.backend.viamedia.commons.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Id;
import jakarta.persistence.MappedSuperclass;
import jakarta.persistence.PostLoad;
import jakarta.persistence.PostPersist;
import jakarta.persistence.Transient;
import org.hibernate.Hibernate;
import org.springframework.data.domain.Persistable;

import java.util.UUID;

/**
 * Superclasse de todas as entidades com chave UUID v7 atribuída pela aplicação no momento da criação.
 * Implementa {@link Persistable} para que o Spring Data faça {@code persist} (e não {@code merge}) em
 * entidades novas, e define igualdade por identificador de forma segura para proxies do Hibernate.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@MappedSuperclass
public abstract class BaseEntity implements Persistable<UUID> {

	@Id
	@Column(name = "id", nullable = false, updatable = false)
	private UUID id = UuidV7.next();

	@Transient
	private boolean newEntity = true;

	@Override
	public UUID getId() {
		return id;
	}

	@Override
	public boolean isNew() {
		return newEntity;
	}

	@PostPersist
	@PostLoad
	void markAsPersisted() {
		this.newEntity = false;
	}

	@Override
	public final boolean equals(Object other) {
		if (this == other) {
			return true;
		}
		if (!(other instanceof BaseEntity entity)) {
			return false;
		}
		return Hibernate.getClass(this) == Hibernate.getClass(entity) && id.equals(entity.getId());
	}

	@Override
	public final int hashCode() {
		return Hibernate.getClass(this).hashCode();
	}

}
