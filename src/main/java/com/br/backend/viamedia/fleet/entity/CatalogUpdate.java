package com.br.backend.viamedia.fleet.entity;

import com.br.backend.viamedia.commons.entity.CreatedEntity;
import com.br.backend.viamedia.commons.validation.DomainGuard;
import com.br.backend.viamedia.fleet.enums.CatalogSource;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Immutable;

import java.util.UUID;

/**
 * Histórico das atualizações do catálogo de veículos: a origem (lista da Uber ou manual), quantos
 * modelos mudaram e quem atualizou.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Getter
@Entity
@Immutable
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "vehicle_catalog_update", indexes = @Index(name = "ix_vehicle_catalog_update_created", columnList = "created_at DESC"))
public class CatalogUpdate extends CreatedEntity {

	@Enumerated(EnumType.STRING)
	@Column(name = "source", nullable = false, length = 10)
	private CatalogSource source;

	@Column(name = "changes", nullable = false)
	private int changes;

	@Column(name = "note", length = 500)
	private String note;

	@Column(name = "updated_by")
	private UUID updatedBy;

	public CatalogUpdate(CatalogSource source, int changes, String note, UUID updatedBy) {
		this.source = DomainGuard.notNull(source, "A origem");
		this.changes = DomainGuard.notNegative(changes, "O número de alterações");
		this.note = DomainGuard.optionalMaxLength(note, 500, "A nota");
		this.updatedBy = updatedBy;
	}

}
