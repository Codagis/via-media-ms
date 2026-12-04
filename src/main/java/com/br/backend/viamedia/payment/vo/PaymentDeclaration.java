package com.br.backend.viamedia.payment.vo;

import com.br.backend.viamedia.commons.validation.DomainGuard;
import com.br.backend.viamedia.commons.vo.FileReference;
import jakarta.persistence.AttributeOverride;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.Embedded;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

/**
 * Declaração de pagamento feita por quem paga (por exemplo, a marca à agência): quando diz ter pago e
 * o comprovativo guardado na nuvem, à espera da confirmação de quem recebe.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Embeddable
public record PaymentDeclaration(
		@Column(name = "declared_paid_at") Instant declaredAt,
		@Embedded
		@AttributeOverride(name = "fileId", column = @Column(name = "declared_proof_file_id"))
		@AttributeOverride(name = "url", column = @Column(name = "declared_proof_url", length = FileReference.MAXIMUM_URL_LENGTH))
		FileReference proof) {

	public PaymentDeclaration {
		DomainGuard.notNull(declaredAt, "O instante da declaração");
	}

	public static PaymentDeclaration now(FileReference proof) {
		return new PaymentDeclaration(Instant.now().truncatedTo(ChronoUnit.MICROS), proof);
	}

}
