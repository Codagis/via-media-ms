package com.br.backend.viamedia.fleet.entity;

import com.br.backend.viamedia.commons.entity.AuditableEntity;
import com.br.backend.viamedia.commons.validation.DomainGuard;
import com.br.backend.viamedia.commons.enums.VehicleCategory;
import com.br.backend.viamedia.commons.vo.LicensePlate;
import com.br.backend.viamedia.commons.vo.Locality;
import com.br.backend.viamedia.fleet.enums.VehicleStatus;
import com.br.backend.viamedia.fleet.vo.VehicleSpecification;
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
 * Veículo de uma frota ou de um motorista independente que pode receber publicidade. Fica ativo depois
 * de validados os documentos; tem as categorias comerciais, a zona habitual e, no máximo, um motorista
 * atribuído.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Getter
@Entity
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(
		name = "vehicle",
		indexes = {
				@Index(name = "ix_vehicle_owner", columnList = "owner_org_id, status"),
				@Index(name = "ux_vehicle_driver", columnList = "driver_id", unique = true),
				@Index(name = "ix_vehicle_location", columnList = "district, municipality")
		})
public class Vehicle extends AuditableEntity {

	@Column(name = "owner_org_id", nullable = false)
	private UUID ownerOrgId;

	@Embedded
	@AttributeOverride(name = "value", column = @Column(name = "plate", nullable = false, unique = true, length = 8))
	private LicensePlate plate;

	@Embedded
	@AttributeOverride(name = "brand", column = @Column(name = "brand", nullable = false, length = 60))
	@AttributeOverride(name = "model", column = @Column(name = "model", nullable = false, length = 80))
	@AttributeOverride(name = "manufactureYear", column = @Column(name = "manufacture_year", nullable = false))
	@AttributeOverride(name = "bodyType", column = @Column(name = "body_type", nullable = false, length = 40))
	private VehicleSpecification specification;

	@Embedded
	@AttributeOverride(name = "district", column = @Column(name = "district", nullable = false, length = 60))
	@AttributeOverride(name = "municipality", column = @Column(name = "municipality", nullable = false, length = 80))
	private Locality locality;

	@Column(name = "habitual_zone", length = 150)
	private String habitualZone;

	@Enumerated(EnumType.STRING)
	@Column(name = "status", nullable = false, length = 15)
	private VehicleStatus status = VehicleStatus.PENDING_DOCS;

	@Column(name = "driver_id")
	private UUID driverId;

	@Getter(AccessLevel.NONE)
	@ElementCollection(fetch = FetchType.EAGER)
	@CollectionTable(
			name = "vehicle_category",
			joinColumns = @JoinColumn(name = "vehicle_id", nullable = false),
			indexes = @Index(name = "ix_vehicle_category_category", columnList = "category"))
	@Enumerated(EnumType.STRING)
	@Column(name = "category", nullable = false, length = 10)
	private Set<VehicleCategory> categories = new HashSet<>();

	public Vehicle(UUID ownerOrgId, LicensePlate plate, VehicleSpecification specification, Locality locality) {
		this.ownerOrgId = DomainGuard.notNull(ownerOrgId, "O dono do veículo");
		this.plate = DomainGuard.notNull(plate, "A matrícula");
		this.specification = DomainGuard.notNull(specification, "A especificação do veículo");
		relocate(locality, null);
	}

	public void relocate(Locality locality, String habitualZone) {
		this.locality = DomainGuard.notNull(locality, "A localidade");
		this.habitualZone = DomainGuard.optionalMaxLength(habitualZone, 150, "A zona habitual");
	}

	public void classify(Set<VehicleCategory> categories) {
		DomainGuard.require(categories != null && !categories.isEmpty(), "O veículo precisa de pelo menos uma categoria.");
		this.categories.clear();
		this.categories.addAll(categories);
	}

	public boolean belongsTo(VehicleCategory category) {
		return categories.contains(category);
	}

	public Set<VehicleCategory> categories() {
		return Set.copyOf(categories);
	}

	public void activate() {
		DomainGuard.require(!categories.isEmpty(), "Classifique o veículo antes de o ativar.");
		this.status = status.transitionTo(VehicleStatus.ACTIVE);
	}

	public void suspend() {
		this.status = status.transitionTo(VehicleStatus.SUSPENDED);
	}

	public boolean isActive() {
		return status.isEligibleForCampaigns();
	}

	public void assignDriver(UUID driverId) {
		this.driverId = DomainGuard.notNull(driverId, "O motorista");
	}

	public void releaseDriver() {
		this.driverId = null;
	}

	public void transferTo(UUID ownerOrgId) {
		this.ownerOrgId = DomainGuard.notNull(ownerOrgId, "O novo dono");
		releaseDriver();
	}

}
