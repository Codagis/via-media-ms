package com.br.backend.viamedia.audit.entity;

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
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.UUID;

/**
 * Acontecimento de negócio registado para consulta (campanha iniciada, vaga libertada, recibo pago...),
 * que alimenta a atividade de cada campanha. Imutável depois de gravado.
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
		name = "domain_event",
		indexes = {
				@Index(name = "ix_domain_event_campaign", columnList = "campaign_id, created_at DESC"),
				@Index(name = "ix_domain_event_type", columnList = "type, created_at DESC")
		})
public class DomainEvent extends CreatedEntity {

	@Column(name = "campaign_id")
	private UUID campaignId;

	@Column(name = "type", nullable = false, length = 80)
	private String type;

	@Column(name = "message", nullable = false, length = 1000)
	private String message;

	@JdbcTypeCode(SqlTypes.JSON)
	@Column(name = "payload", columnDefinition = "jsonb")
	private String payload;

	public DomainEvent(UUID campaignId, String type, String message, String payload) {
		this.campaignId = campaignId;
		this.type = DomainGuard.maxLength(type, 80, "O tipo de evento");
		this.message = DomainGuard.maxLength(message, 1000, "A mensagem");
		this.payload = payload;
	}

}
