package com.br.backend.viamedia.payment.entity;

import com.br.backend.viamedia.commons.entity.BaseEntity;
import com.br.backend.viamedia.commons.validation.DomainGuard;
import com.br.backend.viamedia.commons.vo.Iban;
import com.br.backend.viamedia.commons.vo.Money;
import jakarta.persistence.AttributeOverride;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.UUID;

/**
 * Transferência individual de um lote SEPA, para um recibo ou para um valor a receber: identificador
 * ponta a ponta, beneficiário, IBAN, valor e descritivo. Pertence ao agregado {@link PaymentBatch}.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Getter
@Entity
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(
		name = "payment_batch_item",
		uniqueConstraints = @UniqueConstraint(name = "uq_payment_batch_item_e2e", columnNames = { "batch_id", "end_to_end_id" }),
		indexes = {
				@Index(name = "ix_payment_batch_item_payout", columnList = "payout_id"),
				@Index(name = "ix_payment_batch_item_receivable", columnList = "receivable_id")
		})
public class PaymentBatchItem extends BaseEntity {

	@Getter(AccessLevel.NONE)
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "batch_id", nullable = false, updatable = false)
	private PaymentBatch batch;

	@Column(name = "payout_id", updatable = false)
	private UUID payoutId;

	@Column(name = "receivable_id", updatable = false)
	private UUID receivableId;

	@Column(name = "end_to_end_id", nullable = false, updatable = false, length = 35)
	private String endToEndId;

	@Column(name = "beneficiary_name", nullable = false, length = 70)
	private String beneficiaryName;

	@Embedded
	@AttributeOverride(name = "value", column = @Column(name = "iban", nullable = false, length = 34))
	private Iban iban;

	@Embedded
	@AttributeOverride(name = "amount", column = @Column(name = "amount", nullable = false, precision = 12, scale = 2))
	private Money amount;

	@Column(name = "remittance_info", nullable = false, length = 140)
	private String remittanceInfo;

	private PaymentBatchItem(PaymentBatch batch, String beneficiaryName, Iban iban, Money amount, String remittanceInfo) {
		this.batch = DomainGuard.notNull(batch, "O lote");
		this.endToEndId = batch.nextEndToEndId();
		this.beneficiaryName = DomainGuard.maxLength(beneficiaryName, 70, "O nome do beneficiário");
		this.iban = DomainGuard.notNull(iban, "O IBAN");
		this.amount = DomainGuard.notNull(amount, "O valor");
		DomainGuard.require(!amount.isZero(), "Uma transferência não pode ter valor zero.");
		this.remittanceInfo = DomainGuard.maxLength(remittanceInfo, 140, "O descritivo");
	}

	static PaymentBatchItem forPayout(PaymentBatch batch, PayoutRequest payout, String beneficiaryName, String remittanceInfo) {
		PaymentBatchItem item = new PaymentBatchItem(batch, beneficiaryName, payout.getIban(), payout.netAmount(), remittanceInfo);
		item.payoutId = payout.getId();
		return item;
	}

	static PaymentBatchItem forReceivable(PaymentBatch batch, Receivable receivable, String beneficiaryName, Iban iban, String remittanceInfo) {
		PaymentBatchItem item = new PaymentBatchItem(batch, beneficiaryName, iban, receivable.getAmount(), remittanceInfo);
		item.receivableId = receivable.getId();
		return item;
	}

}
