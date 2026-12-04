package com.br.backend.viamedia.fleet.entity;

import com.br.backend.viamedia.commons.entity.AuditableEntity;
import com.br.backend.viamedia.commons.validation.DomainGuard;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

/**
 * Conversão de conta adiada: uma mudança de tipo que só pode ser aplicada quando terminar a campanha em
 * curso do motorista. Os dados da conversão ficam em JSON até à data efetiva.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Getter
@Entity
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "pending_conversion", indexes = @Index(name = "ix_pending_conversion_due", columnList = "effective_on"))
public class PendingConversion extends AuditableEntity {

	@Column(name = "user_id", nullable = false, unique = true, updatable = false)
	private UUID userId;

	@Column(name = "vehicle_id", nullable = false, updatable = false)
	private UUID vehicleId;

	@Column(name = "campaign_id", nullable = false, updatable = false)
	private UUID campaignId;

	@JdbcTypeCode(SqlTypes.JSON)
	@Column(name = "payload", nullable = false, columnDefinition = "jsonb")
	private String payload;

	@Column(name = "effective_on", nullable = false)
	private LocalDate effectiveOn;

	@Column(name = "executed_at")
	private Instant executedAt;

	public PendingConversion(UUID userId, UUID vehicleId, UUID campaignId, String payload, LocalDate effectiveOn) {
		this.userId = DomainGuard.notNull(userId, "O motorista");
		this.vehicleId = DomainGuard.notNull(vehicleId, "O veículo");
		this.campaignId = DomainGuard.notNull(campaignId, "A campanha");
		this.payload = DomainGuard.notBlank(payload, "Os dados da conversão");
		this.effectiveOn = DomainGuard.notNull(effectiveOn, "A data efetiva");
	}

	public boolean isDue(LocalDate today) {
		return executedAt == null && !today.isBefore(effectiveOn);
	}

	public void markExecuted() {
		DomainGuard.require(executedAt == null, "A conversão já foi aplicada.");
		this.executedAt = Instant.now().truncatedTo(ChronoUnit.MICROS);
	}

}
