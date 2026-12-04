package com.br.backend.viamedia.installation.entity;

import com.br.backend.viamedia.commons.entity.CreatedEntity;
import com.br.backend.viamedia.commons.validation.DomainGuard;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Immutable;

import java.util.UUID;

/**
 * Dano registado num veículo antes da instalação ou na remoção do vinil, com a fotografia que o prova
 * e quem o registou.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Getter
@Entity
@Immutable
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "damage_record", indexes = @Index(name = "ix_damage_record_campaign_vehicle", columnList = "campaign_vehicle_id"))
public class DamageRecord extends CreatedEntity {

	@Column(name = "campaign_vehicle_id", nullable = false)
	private UUID campaignVehicleId;

	@Column(name = "note", nullable = false, length = 1000)
	private String note;

	@Column(name = "photo_id", nullable = false)
	private UUID photoId;

	@Column(name = "recorded_by", nullable = false)
	private UUID recordedBy;

	public DamageRecord(UUID campaignVehicleId, String note, Photo photo, UUID recordedBy) {
		this.campaignVehicleId = DomainGuard.notNull(campaignVehicleId, "O veículo da campanha");
		this.note = DomainGuard.maxLength(note, 1000, "A descrição do dano");
		this.photoId = DomainGuard.notNull(photo, "A fotografia").getId();
		this.recordedBy = DomainGuard.notNull(recordedBy, "Quem regista");
	}

}
