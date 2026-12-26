package com.br.backend.viamedia.payment.entity;

import com.br.backend.viamedia.campaign.enums.PaymentResponsibility;
import com.br.backend.viamedia.commons.entity.AuditableEntity;
import com.br.backend.viamedia.commons.validation.DomainGuard;
import com.br.backend.viamedia.commons.vo.DateRange;
import com.br.backend.viamedia.commons.vo.FileReference;
import com.br.backend.viamedia.commons.vo.Iban;
import com.br.backend.viamedia.commons.vo.LicensePlate;
import com.br.backend.viamedia.commons.vo.Money;
import com.br.backend.viamedia.payment.enums.PayoutStatus;
import com.br.backend.viamedia.payment.vo.FiscalDocument;
import com.br.backend.viamedia.payment.vo.PayoutAmount;
import com.br.backend.viamedia.payment.vo.StatusActor;
import jakarta.persistence.AttributeOverride;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Index;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Recibo de pagamento a um participante (frota ou motorista independente) por uma prestação de uma
 * campanha: período, valores com IVA e retenção, documento fiscal, inclusão em lote SEPA e
 * comprovativo de pagamento. Cada mudança de estado fica registada no histórico.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Getter
@Entity
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(
		name = "payout_request",
		uniqueConstraints = @UniqueConstraint(name = "uq_payout_request", columnNames = { "campaign_id", "beneficiary_org_id", "installment" }),
		indexes = {
				@Index(name = "ix_payout_request_beneficiary", columnList = "beneficiary_org_id, status"),
				@Index(name = "ix_payout_request_payer", columnList = "payer_org_id, status, due_on"),
				@Index(name = "ix_payout_request_status_due", columnList = "status, due_on"),
				@Index(name = "ix_payout_request_batch", columnList = "batch_id")
		})
public class PayoutRequest extends AuditableEntity {

	@Column(name = "beneficiary_org_id", nullable = false, updatable = false)
	private UUID beneficiaryOrgId;

	@Column(name = "campaign_id", nullable = false, updatable = false)
	private UUID campaignId;

	@Column(name = "installment", nullable = false, updatable = false)
	private short installment;

	@Embedded
	@AttributeOverride(name = "startsOn", column = @Column(name = "period_from", nullable = false))
	@AttributeOverride(name = "endsOn", column = @Column(name = "period_to", nullable = false))
	private DateRange period;

	@Column(name = "due_on", nullable = false)
	private LocalDate dueOn;

	@Embedded
	@AttributeOverride(name = "base.amount", column = @Column(name = "amount", nullable = false, precision = 12, scale = 2))
	@AttributeOverride(name = "vatRate", column = @Column(name = "vat_rate", nullable = false, precision = 5, scale = 4))
	@AttributeOverride(name = "vat.amount", column = @Column(name = "vat_amount", nullable = false, precision = 12, scale = 2))
	@AttributeOverride(name = "withholding.amount", column = @Column(name = "withholding_amount", nullable = false, precision = 12, scale = 2))
	private PayoutAmount amount;

	@Enumerated(EnumType.STRING)
	@Column(name = "status", nullable = false, length = 20)
	private PayoutStatus status = PayoutStatus.REQUESTED;

	@Enumerated(EnumType.STRING)
	@Column(name = "paid_by", nullable = false, length = 10)
	private PaymentResponsibility paidBy;

	@Column(name = "payer_org_id")
	private UUID payerOrgId;

	@Embedded
	@AttributeOverride(name = "value", column = @Column(name = "iban", length = 34))
	private Iban iban;

	@Embedded
	private FiscalDocument invoice;

	@Column(name = "funds_received", nullable = false)
	private boolean fundsReceived;

	@Column(name = "rejection_reason", length = 1000)
	private String rejectionReason;

	@Column(name = "batch_id")
	private UUID batchId;

	@Column(name = "exported_at")
	private Instant exportedAt;

	@Column(name = "approved_at")
	private Instant approvedAt;

	@Column(name = "paid_at")
	private Instant paidAt;

	@Embedded
	@AttributeOverride(name = "fileId", column = @Column(name = "paid_proof_file_id"))
	@AttributeOverride(name = "url", column = @Column(name = "paid_proof_url", length = FileReference.MAXIMUM_URL_LENGTH))
	private FileReference paidProof;

	@Getter(AccessLevel.NONE)
	@OneToMany(mappedBy = "payout", cascade = CascadeType.ALL, orphanRemoval = true)
	private List<PayoutLine> lines = new ArrayList<>();

	@Getter(AccessLevel.NONE)
	@OrderBy("createdAt ASC")
	@OneToMany(mappedBy = "payout", cascade = CascadeType.ALL)
	private List<PayoutStatusChange> history = new ArrayList<>();

	public PayoutRequest(UUID beneficiaryOrgId, UUID campaignId, short installment, DateRange period, LocalDate dueOn,
			PayoutAmount amount, PaymentResponsibility paidBy, UUID payerOrgId) {
		this.beneficiaryOrgId = DomainGuard.notNull(beneficiaryOrgId, "O beneficiário");
		this.campaignId = DomainGuard.notNull(campaignId, "A campanha");
		this.installment = (short) DomainGuard.positive(installment, "A prestação");
		this.period = DomainGuard.notNull(period, "O período");
		this.dueOn = DomainGuard.notNull(dueOn, "A data de vencimento");
		this.amount = DomainGuard.notNull(amount, "Os valores");
		this.paidBy = DomainGuard.notNull(paidBy, "Quem paga");
		this.payerOrgId = payerOrgId;
		history.add(new PayoutStatusChange(this, status, StatusActor.SYSTEM, null));
	}

	public PayoutLine addLine(UUID campaignVehicleId, LicensePlate plate, Money lineAmount) {
		requireStatus(PayoutStatus.REQUESTED);
		PayoutLine line = new PayoutLine(this, campaignVehicleId, plate, lineAmount);
		lines.add(line);
		return line;
	}

	public List<PayoutLine> lines() {
		return List.copyOf(lines);
	}

	public List<PayoutStatusChange> history() {
		return List.copyOf(history);
	}

	public void requestInvoice(Iban iban, StatusActor actor) {
		this.iban = DomainGuard.notNull(iban, "O IBAN do beneficiário");
		moveTo(PayoutStatus.AWAITING_INVOICE, actor, null);
	}

	public void uploadInvoice(FiscalDocument invoice, StatusActor actor) {
		this.invoice = DomainGuard.notNull(invoice, "O documento fiscal");
		moveTo(PayoutStatus.INVOICE_UPLOADED, actor, null);
	}

	public void validateInvoice(StatusActor actor) {
		DomainGuard.require(invoice.matches(amount.base().plus(amount.vat())), "O valor do documento fiscal não corresponde ao recibo.");
		moveTo(PayoutStatus.INVOICE_VALID, actor, null);
	}

	public void rejectInvoice(StatusActor actor, String reason) {
		this.rejectionReason = DomainGuard.maxLength(reason, 1000, "O motivo");
		moveTo(PayoutStatus.AWAITING_INVOICE, actor, reason);
	}

	public void markFundsReceived() {
		this.fundsReceived = true;
	}

	public void approve(StatusActor actor) {
		moveTo(PayoutStatus.APPROVED, actor, null);
		this.approvedAt = now();
	}

	public void includeInBatch(UUID batchId) {
		requireStatus(PayoutStatus.APPROVED);
		this.batchId = DomainGuard.notNull(batchId, "O lote");
		this.exportedAt = now();
	}

	public void markPaid(FileReference proof, StatusActor actor) {
		moveTo(PayoutStatus.PAID, actor, null);
		this.paidProof = proof;
		this.paidAt = now();
	}

	public void markFailed(StatusActor actor, String reason) {
		moveTo(PayoutStatus.FAILED, actor, DomainGuard.maxLength(reason, 1000, "O motivo"));
		this.batchId = null;
	}

	public void reject(StatusActor actor, String reason) {
		this.rejectionReason = DomainGuard.maxLength(reason, 1000, "O motivo");
		moveTo(PayoutStatus.REJECTED, actor, reason);
	}

	public Money netAmount() {
		return amount.net();
	}

	private void moveTo(PayoutStatus target, StatusActor actor, String note) {
		this.status = status.transitionTo(target);
		history.add(new PayoutStatusChange(this, target, actor, note));
	}

	private void requireStatus(PayoutStatus expected) {
		DomainGuard.require(status == expected, "O recibo não está no estado " + expected + ".");
	}

	private static Instant now() {
		return Instant.now().truncatedTo(ChronoUnit.MICROS);
	}

}
