package com.br.backend.viamedia.payment.vo;

import com.br.backend.viamedia.commons.validation.DomainGuard;
import com.br.backend.viamedia.commons.vo.FileReference;
import com.br.backend.viamedia.commons.vo.Money;
import com.br.backend.viamedia.payment.enums.FiscalDocumentType;
import jakarta.persistence.AttributeOverride;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.Embedded;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

/**
 * Documento fiscal entregue pelo participante para receber (recibo verde ou fatura-recibo): tipo,
 * ficheiro na nuvem, número, valor declarado e instante do envio.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Embeddable
public record FiscalDocument(
		@Enumerated(EnumType.STRING) @Column(name = "invoice_type", length = 20) FiscalDocumentType type,
		@Embedded
		@AttributeOverride(name = "fileId", column = @Column(name = "invoice_file_id"))
		@AttributeOverride(name = "url", column = @Column(name = "invoice_url", length = FileReference.MAXIMUM_URL_LENGTH))
		FileReference file,
		@Column(name = "invoice_number", length = 70) String number,
		@Embedded
		@AttributeOverride(name = "amount", column = @Column(name = "invoice_amount", precision = 12, scale = 2))
		Money amount,
		@Column(name = "invoice_uploaded_at") Instant uploadedAt) {

	public FiscalDocument {
		DomainGuard.notNull(type, "O tipo de documento fiscal");
		DomainGuard.notNull(file, "O ficheiro do documento fiscal");
		number = DomainGuard.maxLength(number, 70, "O número do documento fiscal");
		DomainGuard.notNull(amount, "O valor do documento fiscal");
		DomainGuard.notNull(uploadedAt, "O instante do envio");
	}

	public static FiscalDocument uploadedNow(FiscalDocumentType type, FileReference file, String number, Money amount) {
		return new FiscalDocument(type, file, number, amount, Instant.now().truncatedTo(ChronoUnit.MICROS));
	}

	public boolean matches(Money expected) {
		return amount.compareTo(expected) == 0;
	}

}
