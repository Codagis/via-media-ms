package com.br.backend.viamedia.payment.enums;

import com.br.backend.viamedia.commons.enums.DomainEnum;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Pagamento a que um problema diz respeito.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Getter
@RequiredArgsConstructor
public enum IssueKind implements DomainEnum {

	PAYOUT("Pagamento ao participante", "Pagamento a um independente ou a uma frota."),

	RECEIVABLE("Pagamento entre empresas", "Valor entre marca, agência e Via Media."),

	REPASSE("Repasse da frota", "Pagamento da frota ao motorista.");

	private final String label;

	private final String description;

}
