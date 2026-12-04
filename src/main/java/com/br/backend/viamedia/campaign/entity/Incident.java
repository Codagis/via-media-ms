package com.br.backend.viamedia.campaign.entity;

import com.br.backend.viamedia.campaign.enums.IncidentStatus;
import com.br.backend.viamedia.campaign.enums.IncidentType;
import com.br.backend.viamedia.commons.entity.AuditableEntity;
import com.br.backend.viamedia.commons.validation.DomainGuard;
import com.br.backend.viamedia.commons.vo.ActorStamp;
import jakarta.persistence.AttributeOverride;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.UUID;

/**
 * Incidente reportado sobre um veículo em campanha (acidente, dano no vinil, substituição,
 * imobilização ou avaria) e a sua resolução pela Via Media.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Getter
@Entity
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(
		name = "incident",
		indexes = {
				@Index(name = "ix_incident_campaign_vehicle", columnList = "campaign_vehicle_id"),
				@Index(name = "ix_incident_open", columnList = "created_at")
		})
public class Incident extends AuditableEntity {

	@Column(name = "campaign_vehicle_id", nullable = false, updatable = false)
	private UUID campaignVehicleId;

	@Column(name = "reporter_id", nullable = false, updatable = false)
	private UUID reporterId;

	@Enumerated(EnumType.STRING)
	@Column(name = "type", nullable = false, length = 20)
	private IncidentType type;

	@Column(name = "description", nullable = false, length = 2000)
	private String description;

	@Enumerated(EnumType.STRING)
	@Column(name = "status", nullable = false, length = 10)
	private IncidentStatus status = IncidentStatus.OPEN;

	@Column(name = "resolution", length = 1000)
	private String resolution;

	@Embedded
	@AttributeOverride(name = "actorId", column = @Column(name = "resolved_by"))
	@AttributeOverride(name = "occurredAt", column = @Column(name = "resolved_at"))
	private ActorStamp resolved;

	public Incident(UUID campaignVehicleId, UUID reporterId, IncidentType type, String description) {
		this.campaignVehicleId = DomainGuard.notNull(campaignVehicleId, "O veículo da campanha");
		this.reporterId = DomainGuard.notNull(reporterId, "Quem reporta");
		this.type = DomainGuard.notNull(type, "O tipo de incidente");
		this.description = DomainGuard.maxLength(description, 2000, "A descrição");
	}

	public void resolve(UUID reviewer, String resolution) {
		this.status = status.transitionTo(IncidentStatus.RESOLVED);
		this.resolution = DomainGuard.maxLength(resolution, 1000, "A resolução");
		this.resolved = ActorStamp.now(reviewer);
	}

}
