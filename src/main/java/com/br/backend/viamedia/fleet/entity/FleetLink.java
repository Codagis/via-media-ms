package com.br.backend.viamedia.fleet.entity;

import com.br.backend.viamedia.commons.entity.CreatedEntity;
import com.br.backend.viamedia.commons.validation.DomainGuard;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Immutable;

import java.util.UUID;

/**
 * Ligação entre uma frota e um motorista independente: a frota passa a ver o motorista e pode
 * convidá-lo para campanhas, sem que ele deixe de ser independente.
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
		name = "fleet_link",
		uniqueConstraints = @UniqueConstraint(name = "uq_fleet_link", columnNames = { "fleet_org_id", "independent_org_id" }),
		indexes = @Index(name = "ix_fleet_link_independent", columnList = "independent_org_id"))
public class FleetLink extends CreatedEntity {

	@Column(name = "fleet_org_id", nullable = false)
	private UUID fleetOrgId;

	@Column(name = "independent_org_id", nullable = false)
	private UUID independentOrgId;

	@Column(name = "user_id", nullable = false)
	private UUID userId;

	public FleetLink(UUID fleetOrgId, UUID independentOrgId, UUID userId) {
		this.fleetOrgId = DomainGuard.notNull(fleetOrgId, "A frota");
		this.independentOrgId = DomainGuard.notNull(independentOrgId, "O independente");
		this.userId = DomainGuard.notNull(userId, "O motorista");
	}

}
