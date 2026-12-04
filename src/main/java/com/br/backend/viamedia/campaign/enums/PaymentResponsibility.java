package com.br.backend.viamedia.campaign.enums;

import com.br.backend.viamedia.commons.enums.DomainEnum;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Quem paga os participantes da campanha, conforme o plano contratado.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Getter
@RequiredArgsConstructor
public enum PaymentResponsibility implements DomainEnum {

	VIA_MEDIA("Via Media", "A Via Media paga aos participantes e cobra à empresa de publicidade."),

	AGENCY("Empresa de publicidade", "A própria empresa de publicidade paga aos participantes.");

	private final String label;

	private final String description;

}
