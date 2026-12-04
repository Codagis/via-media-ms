package com.br.backend.viamedia.document.enums;

import com.br.backend.viamedia.commons.enums.DomainEnum;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Entidade a que um documento pertence.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Getter
@RequiredArgsConstructor
public enum DocumentOwnerType implements DomainEnum {

	VEHICLE("Veículo", "Documento de uma viatura."),

	USER("Pessoa", "Documento de uma pessoa."),

	ORGANIZATION("Organização", "Documento de uma empresa.");

	private final String label;

	private final String description;

}
