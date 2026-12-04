package com.br.backend.viamedia.organization.enums;

import com.br.backend.viamedia.commons.enums.DomainEnum;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Pacote contratado pela empresa de publicidade.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Getter
@RequiredArgsConstructor
public enum ServicePackage implements DomainEnum {

	WITH_PAYMENTS("Com pagamentos", "A Via Media faz os pagamentos aos participantes."),

	PLATFORM_ONLY("Só plataforma", "A empresa de publicidade usa a plataforma e paga ela própria.");

	private final String label;

	private final String description;

}
