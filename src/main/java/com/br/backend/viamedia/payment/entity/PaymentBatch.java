package com.br.backend.viamedia.payment.entity;

import com.br.backend.viamedia.commons.entity.AuditableEntity;
import com.br.backend.viamedia.commons.validation.DomainGuard;
import com.br.backend.viamedia.commons.vo.FileReference;
import com.br.backend.viamedia.commons.vo.Iban;
import com.br.backend.viamedia.commons.vo.Money;
import com.br.backend.viamedia.payment.enums.BatchStatus;
import jakarta.persistence.AttributeOverride;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Index;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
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
 * Lote de transferências SEPA (pain.001) gerado por quem paga: as transferências incluídas, o total,
 * a data de execução, os ficheiros XML e CSV exportados para a nuvem e o comprovativo de pagamento.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Getter
@Entity
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(
		name = "payment_batch",
		indexes = {
				@Index(name = "ix_payment_batch_payer", columnList = "payer_org_id, status"),
				@Index(name = "ix_payment_batch_created", columnList = "created_at DESC")
		})
public class PaymentBatch extends AuditableEntity {

	@Column(name = "reference", nullable = false, unique = true, updatable = false, length = 35)
	private String reference;

	@Column(name = "payer_org_id", updatable = false)
	private UUID payerOrgId;

	@Column(name = "created_by", nullable = false, updatable = false)
	private UUID createdBy;

	@Enumerated(EnumType.STRING)
	@Column(name = "status", nullable = false, length = 10)
	private BatchStatus status = BatchStatus.GENERATED;

	@Embedded
	@AttributeOverride(name = "amount", column = @Column(name = "total", nullable = false, precision = 14, scale = 2))
	private Money total = Money.ZERO;

	@Column(name = "execution_date", nullable = false)
	private LocalDate executionDate;

	@Embedded
	@AttributeOverride(name = "fileId", column = @Column(name = "xml_file_id"))
	@AttributeOverride(name = "url", column = @Column(name = "xml_url", length = FileReference.MAXIMUM_URL_LENGTH))
	private FileReference xml;

	@Embedded
	@AttributeOverride(name = "fileId", column = @Column(name = "csv_file_id"))
	@AttributeOverride(name = "url", column = @Column(name = "csv_url", length = FileReference.MAXIMUM_URL_LENGTH))
	private FileReference csv;

	@Column(name = "exported_at")
	private Instant exportedAt;

	@Column(name = "paid_at")
	private Instant paidAt;

	@Embedded
	@AttributeOverride(name = "fileId", column = @Column(name = "proof_file_id"))
	@AttributeOverride(name = "url", column = @Column(name = "proof_url", length = FileReference.MAXIMUM_URL_LENGTH))
	private FileReference proof;

	@Getter(AccessLevel.NONE)
	@OneToMany(mappedBy = "batch", cascade = CascadeType.ALL, orphanRemoval = true)
	private List<PaymentBatchItem> items = new ArrayList<>();

	public PaymentBatch(String reference, UUID payerOrgId, UUID createdBy, LocalDate executionDate) {
		this.reference = DomainGuard.maxLength(reference, 35, "A referência do lote");
		this.payerOrgId = payerOrgId;
		this.createdBy = DomainGuard.notNull(createdBy, "Quem gera o lote");
		this.executionDate = DomainGuard.notNull(executionDate, "A data de execução");
	}

	public PaymentBatchItem addPayout(PayoutRequest payout, String beneficiaryName, String remittanceInfo) {
		PaymentBatchItem item = PaymentBatchItem.forPayout(this, payout, beneficiaryName, remittanceInfo);
		payout.includeInBatch(getId());
		return register(item);
	}

	public PaymentBatchItem addReceivable(Receivable receivable, String beneficiaryName, Iban iban, String remittanceInfo) {
		PaymentBatchItem item = PaymentBatchItem.forReceivable(this, receivable, beneficiaryName, iban, remittanceInfo);
		receivable.markExported();
		return register(item);
	}

	public List<PaymentBatchItem> items() {
		return List.copyOf(items);
	}

	public void markExported(FileReference xml, FileReference csv) {
		DomainGuard.require(!items.isEmpty(), "O lote não tem transferências.");
		this.xml = DomainGuard.notNull(xml, "O ficheiro XML");
		this.csv = csv;
		this.status = status.transitionTo(BatchStatus.EXPORTED);
		this.exportedAt = now();
	}

	public void exportForDownload() {
		DomainGuard.require(!items.isEmpty(), "O lote não tem transferências.");
		this.status = status.transitionTo(BatchStatus.EXPORTED);
		this.exportedAt = now();
	}

	public void markPaid(FileReference proof) {
		this.status = status.transitionTo(BatchStatus.PAID);
		this.proof = proof;
		this.paidAt = now();
	}

	public String nextEndToEndId() {
		return reference + "-" + (items.size() + 1);
	}

	private PaymentBatchItem register(PaymentBatchItem item) {
		requireStatus(BatchStatus.GENERATED);
		items.add(item);
		this.total = total.plus(item.getAmount());
		return item;
	}

	private void requireStatus(BatchStatus expected) {
		DomainGuard.require(status == expected, "O lote não está no estado " + expected + ".");
	}

	private static Instant now() {
		return Instant.now().truncatedTo(ChronoUnit.MICROS);
	}

}
