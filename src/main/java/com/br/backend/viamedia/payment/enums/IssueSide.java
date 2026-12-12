package com.br.backend.viamedia.payment.enums;

import com.br.backend.viamedia.commons.enums.DomainEnum;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Parte de uma conversa sobre um problema de pagamento: quem recebe (e normalmente reporta), quem paga e a Via Media,
 * quando lhe pedem ajuda. Só as duas partes do pagamento podem pedir ajuda.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Getter
@RequiredArgsConstructor
public enum IssueSide implements DomainEnum {

	REPORTER("Quem recebe", "Quem devia receber o pagamento.", true),

	PAYER("Quem pagou", "A parte responsável pelo pagamento.", true),

	PLATFORM("Via Media", "A Via Media, chamada a ajudar.", false);

	private final String label;

	private final String description;

	private final boolean party;

}
