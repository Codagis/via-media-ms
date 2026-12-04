package com.br.backend.viamedia.payment.enums;

import com.br.backend.viamedia.commons.enums.DomainEnum;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Documento fiscal emitido por quem recebe: recibo verde (independente) ou fatura-recibo (frota).
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Getter
@RequiredArgsConstructor
public enum FiscalDocumentType implements DomainEnum {

	FREELANCE_RECEIPT("Recibo verde", "Emitido por trabalhadores independentes."),

	INVOICE_RECEIPT("Fatura-recibo", "Emitida por empresas.");

	private final String label;

	private final String description;

}
