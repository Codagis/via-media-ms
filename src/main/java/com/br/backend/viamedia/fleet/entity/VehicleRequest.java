package com.br.backend.viamedia.fleet.entity;

import com.br.backend.viamedia.commons.entity.AuditableEntity;
import com.br.backend.viamedia.commons.validation.DomainGuard;
import com.br.backend.viamedia.commons.vo.ActorStamp;
import com.br.backend.viamedia.fleet.enums.UberCategory;
import com.br.backend.viamedia.fleet.enums.VehicleRequestStatus;
import jakarta.persistence.AttributeOverride;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Embedded;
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
import java.util.UUID;

/**
 * Pedido de uma frota ou de um independente para incluir no catálogo um modelo de veículo que ainda não
 * existe, decidido pela Via Media.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Getter
@Entity
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(
		name = "vehicle_request",
		indexes = {
				@Index(name = "ix_vehicle_request_status", columnList = "status, created_at"),
				@Index(name = "ix_vehicle_request_org", columnList = "organization_id")
		})
public class VehicleRequest extends AuditableEntity {

	@Column(name = "organization_id", nullable = false, updatable = false)
	private UUID organizationId;

	@Column(name = "requested_by", nullable = false, updatable = false)
	private UUID requestedBy;

	@Column(name = "brand", nullable = false, length = 60)
	private String brand;

	@Column(name = "model", nullable = false, length = 80)
	private String model;

	@Column(name = "manufacture_year")
	private Short manufactureYear;

	@Column(name = "note", length = 500)
	private String note;

	@Getter(AccessLevel.NONE)
	@ElementCollection(fetch = FetchType.EAGER)
	@CollectionTable(name = "vehicle_request_category", joinColumns = @JoinColumn(name = "request_id", nullable = false))
	@Enumerated(EnumType.STRING)
	@Column(name = "category", nullable = false, length = 10)
	private Set<UberCategory> categories = new HashSet<>();

	@Enumerated(EnumType.STRING)
	@Column(name = "status", nullable = false, length = 10)
	private VehicleRequestStatus status = VehicleRequestStatus.PENDING;

	@Column(name = "resolution", length = 500)
	private String resolution;

	@Embedded
	@AttributeOverride(name = "actorId", column = @Column(name = "resolved_by"))
	@AttributeOverride(name = "occurredAt", column = @Column(name = "resolved_at"))
	private ActorStamp resolved;

	public VehicleRequest(UUID organizationId, UUID requestedBy, String brand, String model, Short manufactureYear, String note) {
		this.organizationId = DomainGuard.notNull(organizationId, "A organização");
		this.requestedBy = DomainGuard.notNull(requestedBy, "Quem pede");
		this.brand = DomainGuard.maxLength(brand, 60, "A marca");
		this.model = DomainGuard.maxLength(model, 80, "O modelo");
		this.manufactureYear = manufactureYear;
		this.note = DomainGuard.optionalMaxLength(note, 500, "A nota");
	}

	public void suggestCategories(Set<UberCategory> categories) {
		this.categories.clear();
		this.categories.addAll(DomainGuard.notNull(categories, "As categorias"));
	}

	public Set<UberCategory> categories() {
		return Set.copyOf(categories);
	}

	public void markAdded(UUID reviewer, String resolution) {
		resolve(VehicleRequestStatus.ADDED, reviewer, resolution);
	}

	public void reject(UUID reviewer, String resolution) {
		resolve(VehicleRequestStatus.REJECTED, reviewer, DomainGuard.notBlank(resolution, "O motivo"));
	}

	private void resolve(VehicleRequestStatus outcome, UUID reviewer, String text) {
		this.status = status.transitionTo(outcome);
		this.resolution = DomainGuard.optionalMaxLength(text, 500, "A resposta");
		this.resolved = ActorStamp.now(reviewer);
	}

}
