package com.br.backend.viamedia.payment.entity;

import com.br.backend.viamedia.commons.entity.CreatedEntity;
import com.br.backend.viamedia.commons.validation.DomainGuard;
import com.br.backend.viamedia.payment.enums.ReminderType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Immutable;

import java.util.UUID;

/**
 * Registo de um lembrete de pagamento enviado (documento fiscal em falta, vencimento da marca...).
 * A restrição de unicidade garante que o mesmo lembrete nunca é enviado duas vezes.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Getter
@Entity
@Immutable
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "payment_reminder", uniqueConstraints = @UniqueConstraint(name = "uq_payment_reminder", columnNames = { "campaign_id", "organization_id", "installment", "type" }))
public class PaymentReminder extends CreatedEntity {

	@Column(name = "campaign_id", nullable = false)
	private UUID campaignId;

	@Column(name = "organization_id", nullable = false)
	private UUID organizationId;

	@Column(name = "installment", nullable = false)
	private short installment;

	@Enumerated(EnumType.STRING)
	@Column(name = "type", nullable = false, length = 20)
	private ReminderType type;

	public PaymentReminder(UUID campaignId, UUID organizationId, short installment, ReminderType type) {
		this.campaignId = DomainGuard.notNull(campaignId, "A campanha");
		this.organizationId = DomainGuard.notNull(organizationId, "A conta");
		this.installment = (short) DomainGuard.positive(installment, "A prestação");
		this.type = DomainGuard.notNull(type, "O tipo de lembrete");
	}

}
