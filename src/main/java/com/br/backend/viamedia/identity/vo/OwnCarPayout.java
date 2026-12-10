package com.br.backend.viamedia.identity.vo;

import com.br.backend.viamedia.commons.validation.DomainGuard;
import com.br.backend.viamedia.commons.vo.FileReference;
import com.br.backend.viamedia.commons.vo.Iban;
import com.br.backend.viamedia.commons.vo.Money;
import com.br.backend.viamedia.identity.enums.IbanValidationStatus;
import jakarta.persistence.AttributeOverride;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.Embedded;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;

/**
 * Pagamento de um motorista de frota que usa carro próprio: o valor mensal que a frota lhe repassa (definido pela
 * frota; fica vazio quando o motorista se regista pelo convite) e o IBAN onde recebe, com o comprovativo guardado na
 * nuvem (enviado depois de entrar, quando o registo foi pelo convite) e o estado da validação desse IBAN.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Embeddable
public record OwnCarPayout(
		@Embedded
		@AttributeOverride(name = "amount", column = @Column(name = "monthly_amount", precision = 10, scale = 2))
		Money monthlyAmount,
		@Embedded
		@AttributeOverride(name = "value", column = @Column(name = "iban", length = 34))
		Iban iban,
		@Embedded
		@AttributeOverride(name = "fileId", column = @Column(name = "iban_proof_file_id"))
		@AttributeOverride(name = "url", column = @Column(name = "iban_proof_url", length = FileReference.MAXIMUM_URL_LENGTH))
		FileReference ibanProof,
		@Enumerated(EnumType.STRING)
		@Column(name = "iban_status", length = 10)
		IbanValidationStatus ibanStatus,
		@Column(name = "iban_note", length = 500)
		String ibanNote) {

	public OwnCarPayout {
		DomainGuard.notNull(iban, "O IBAN");
		DomainGuard.notNull(ibanStatus, "O estado do IBAN");
		ibanNote = DomainGuard.optionalMaxLength(ibanNote, 500, "A nota do IBAN");
	}

	public static OwnCarPayout submit(Money monthlyAmount, Iban iban, FileReference ibanProof) {
		return new OwnCarPayout(monthlyAmount, iban, ibanProof, IbanValidationStatus.PENDING, null);
	}

	public OwnCarPayout validate() {
		return new OwnCarPayout(monthlyAmount, iban, ibanProof, ibanStatus.transitionTo(IbanValidationStatus.VALIDATED), null);
	}

	public OwnCarPayout reject(String reason) {
		return new OwnCarPayout(monthlyAmount, iban, ibanProof, ibanStatus.transitionTo(IbanValidationStatus.REJECTED), DomainGuard.notBlank(reason, "O motivo"));
	}

}
