package com.br.backend.viamedia.commons.exception;

import java.io.Serial;
import java.util.Map;

/**
 * Regra de negócio não cumprida em campos concretos de um pedido (por exemplo, um NIF já registado): leva a
 * mensagem de cada campo, para a tela a mostrar junto dele. A resposta é a de {@link DomainRuleViolationException},
 * com os campos em {@code fields}.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 08/12/2026
 */
public class InvalidFieldsException extends DomainRuleViolationException {

	@Serial
	private static final long serialVersionUID = 1L;

	private final transient Map<String, String> fields;

	public InvalidFieldsException(Map<String, String> fields) {
		super("Verifique os dados assinalados.");
		this.fields = Map.copyOf(fields);
	}

	public Map<String, String> getFields() {
		return fields;
	}

}
