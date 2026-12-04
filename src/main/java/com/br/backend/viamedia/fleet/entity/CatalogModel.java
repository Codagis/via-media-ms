package com.br.backend.viamedia.fleet.entity;

import com.br.backend.viamedia.commons.entity.AuditableEntity;
import com.br.backend.viamedia.commons.validation.DomainGuard;
import com.br.backend.viamedia.fleet.enums.CatalogSource;
import com.br.backend.viamedia.fleet.enums.UberCategory;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.HashSet;
import java.util.Set;

/**
 * Modelo do catálogo de veículos (marca e modelo) com as categorias da Uber em que é aceite. Alimenta a
 * classificação automática dos veículos registados.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Getter
@Entity
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "vehicle_catalog_model", indexes = @Index(name = "ux_vehicle_catalog_model", columnList = "brand, model", unique = true))
public class CatalogModel extends AuditableEntity {

	@Column(name = "brand", nullable = false, length = 60)
	private String brand;

	@Column(name = "model", nullable = false, length = 80)
	private String model;

	@Enumerated(EnumType.STRING)
	@Column(name = "source", nullable = false, length = 10)
	private CatalogSource source;

	@Getter(AccessLevel.NONE)
	@ElementCollection(fetch = FetchType.EAGER)
	@CollectionTable(name = "vehicle_catalog_model_category", joinColumns = @JoinColumn(name = "model_id", nullable = false))
	@Enumerated(EnumType.STRING)
	@Column(name = "category", nullable = false, length = 10)
	private Set<UberCategory> categories = new HashSet<>();

	public CatalogModel(String brand, String model, CatalogSource source, Set<UberCategory> categories) {
		this.brand = DomainGuard.maxLength(brand, 60, "A marca");
		this.model = DomainGuard.maxLength(model, 80, "O modelo");
		reclassify(source, categories);
	}

	public void reclassify(CatalogSource source, Set<UberCategory> categories) {
		this.source = DomainGuard.notNull(source, "A origem");
		this.categories.clear();
		this.categories.addAll(DomainGuard.notNull(categories, "As categorias"));
	}

	public Set<UberCategory> categories() {
		return Set.copyOf(categories);
	}

}
