package com.br.backend.viamedia.payment.enums;

import com.br.backend.viamedia.commons.enums.DomainEnum;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Lembrete de pagamento já enviado; evita repetir o mesmo aviso.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Getter
@RequiredArgsConstructor
public enum ReminderType implements DomainEnum {

	DOCUMENT_48H("Documento fiscal em 48 h", "Falta enviar o documento fiscal; o prazo termina em 48 horas."),

	DOCUMENT_DUE_DAY("Documento fiscal hoje", "O prazo do documento fiscal termina hoje."),

	BRAND_BEFORE_DUE("Pagamento da marca a vencer", "O pagamento da marca vence em breve."),

	BRAND_DUE_DAY("Pagamento da marca hoje", "O pagamento da marca vence hoje.");

	private final String label;

	private final String description;

}
