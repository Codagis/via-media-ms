package com.br.backend.viamedia.commons.enums;

import com.br.backend.viamedia.commons.exception.DomainRuleViolationException;

import java.util.Arrays;

/**
 * Contrato comum das enumerações do domínio: cada valor tem um rótulo para mostrar ao utilizador e uma
 * descrição do que significa. O nome da constante é o código gravado na base de dados.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
public interface DomainEnum {

	String getLabel();

	String getDescription();

	static <E extends Enum<E> & DomainEnum> E fromCode(Class<E> type, String code) {
		return Arrays.stream(type.getEnumConstants())
				.filter(constant -> constant.name().equalsIgnoreCase(code))
				.findFirst()
				.orElseThrow(() -> new DomainRuleViolationException("Código desconhecido em " + type.getSimpleName() + ": " + code + "."));
	}

}
