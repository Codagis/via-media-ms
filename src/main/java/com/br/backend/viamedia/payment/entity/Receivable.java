package com.br.backend.viamedia.payment.entity;

import com.br.backend.viamedia.commons.entity.AuditableEntity;
import com.br.backend.viamedia.commons.validation.DomainGuard;
import com.br.backend.viamedia.commons.vo.FileReference;
import com.br.backend.viamedia.commons.vo.Iban;
import com.br.backend.viamedia.commons.vo.Money;
import com.br.backend.viamedia.payment.enums.ReceivableLeg;
import com.br.backend.viamedia.payment.enums.ReceivableStatus;
import com.br.backend.viamedia.payment.vo.PaymentDeclaration;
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

import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

/**
 * Valor a receber numa campanha, numa de duas pernas: da marca à empresa de publicidade ou da empresa
 * de publicidade à Via Media. Acompanha a declaração de pagamento de quem paga, a confirmação de quem
 * recebe, os lembretes e o atraso.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Getter
@Entity
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(
		name = "receivable",
		indexes = {
				@Index(name = "ux_receivable", columnList = "campaign_id, leg, installment", unique = true),
				@Index(name = "ix_receivable_from", columnList = "from_org_id, status, due_on"),
				@Index(name = "ix_receivable_to", columnList = "to_org_id, status, due_on"),
				@Index(name = "ix_receivable_open_due", columnList = "due_on")
		})
public class Receivable extends AuditableEntity {

	@Column(name = "campaign_id", nullable = false, updatable = false)
	private UUID campaignId;

	@Enumerated(EnumType.STRING)
	@Column(name = "leg", nullable = false, updatable = false, length = 20)
	private ReceivableLeg leg;

	@Column(name = "installment", updatable = false)
	private Short installment;

	@Column(name = "from_org_id", nullable = false, updatable = false)
	private UUID fromOrgId;

	@Column(name = "to_org_id", updatable = false)
	private UUID toOrgId;

	@Embedded
	@AttributeOverride(name = "value", column = @Column(name = "to_iban", length = 34))
	private Iban toIban;

	@Embedded
	@AttributeOverride(name = "amount", column = @Column(name = "amount", nullable = false, precision = 12, scale = 2))
	private Money amount;

	@Column(name = "due_on", nullable = false)
	private LocalDate dueOn;

	@Enumerated(EnumType.STRING)
	@Column(name = "status", nullable = false, length = 10)
	private ReceivableStatus status = ReceivableStatus.PENDING;

	@Column(name = "paid_at")
	private Instant paidAt;

	@Embedded
	@AttributeOverride(name = "fileId", column = @Column(name = "proof_file_id"))
	@AttributeOverride(name = "url", column = @Column(name = "proof_url", length = FileReference.MAXIMUM_URL_LENGTH))
	private FileReference proof;

	@Embedded
	private PaymentDeclaration declaration;

	@Column(name = "exported_at")
	private Instant exportedAt;

	@Column(name = "reminder_sent_at")
	private Instant reminderSentAt;

	@Column(name = "due_notice_sent_at")
	private Instant dueNoticeSentAt;

	@Column(name = "overdue_notice_sent_at")
	private Instant overdueNoticeSentAt;

	public Receivable(UUID campaignId, ReceivableLeg leg, Short installment, UUID fromOrgId, UUID toOrgId, Iban toIban, Money amount, LocalDate dueOn) {
		this.campaignId = DomainGuard.notNull(campaignId, "A campanha");
		this.leg = DomainGuard.notNull(leg, "A perna do pagamento");
		DomainGuard.require(installment == null || installment > 0, "A prestação deve ser maior que zero.");
		this.installment = installment;
		this.fromOrgId = DomainGuard.notNull(fromOrgId, "Quem paga");
		this.toOrgId = toOrgId;
		this.toIban = toIban;
		this.amount = DomainGuard.notNull(amount, "O valor");
		this.dueOn = DomainGuard.notNull(dueOn, "A data de vencimento");
	}

	public void declarePaid(FileReference proof) {
		requireOpen();
		this.declaration = PaymentDeclaration.now(proof);
	}

	public void confirmPaid(FileReference proof) {
		this.status = status.transitionTo(ReceivableStatus.PAID);
		this.proof = proof;
		this.paidAt = now();
	}

	public void agree(Money amount, LocalDate dueOn, LocalDate today) {
		requireOpen();
		DomainGuard.require(DomainGuard.notNull(amount, "O valor").amount().signum() > 0, "Indique um valor maior que zero.");
		this.amount = amount;
		this.dueOn = DomainGuard.notNull(dueOn, "A data de vencimento");
		this.reminderSentAt = null;
		this.dueNoticeSentAt = null;
		ReceivableStatus next = ReceivableStatus.PENDING;
		if (today.isAfter(dueOn)) {
			next = ReceivableStatus.OVERDUE;
		}
		if (next != status) {
			this.status = status.transitionTo(next);
		}
	}

	public void payToPlatform(FileReference proof) {
		DomainGuard.require(leg == ReceivableLeg.AGENCY_TO_PLATFORM, "Só as prestações à Via Media recebem baixa da agência.");
		DomainGuard.notNull(proof, "O comprovativo");
		declarePaid(proof);
		confirmPaid(proof);
	}

	public void confirmReceived() {
		DomainGuard.require(amount.amount().signum() > 0, "Indique o valor e a data antes de marcar como recebido.");
		confirmPaid(null);
	}

	public void markOverdue(LocalDate today) {
		DomainGuard.require(today.isAfter(dueOn), "O valor ainda não venceu.");
		this.status = status.transitionTo(ReceivableStatus.OVERDUE);
	}

	public void markExported() {
		this.exportedAt = now();
	}

	public void markReminderSent() {
		this.reminderSentAt = now();
	}

	public void markDueNoticeSent() {
		this.dueNoticeSentAt = now();
	}

	public void markOverdueNoticeSent() {
		this.overdueNoticeSentAt = now();
	}

	public boolean isPaid() {
		return status == ReceivableStatus.PAID;
	}

	private void requireOpen() {
		DomainGuard.require(!isPaid(), "O valor já está pago.");
	}

	private static Instant now() {
		return Instant.now().truncatedTo(ChronoUnit.MICROS);
	}

}
