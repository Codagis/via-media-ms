package com.br.backend.viamedia.identity.enums;

import com.br.backend.viamedia.commons.enums.DomainEnum;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Tipos de aviso nas preferências de notificação (US-19.03). Só as novas campanhas e o marketing podem ser
 * desligados; as confirmações, os pagamentos, os alertas e os bloqueios são obrigatórios.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 10/12/2026
 */
@Getter
@RequiredArgsConstructor
public enum NotificationTopic implements DomainEnum {

	NEW_CAMPAIGNS("Novas campanhas", "Campanhas abertas para o seu carro ou a sua conta.", true),

	MARKETING("Marketing", "Novidades e promoções da Via Media.", true),

	CONFIRMATIONS("Confirmações", "Pedidos de confirmação e lembretes das campanhas em que participa.", false),

	PAYMENTS("Pagamentos", "Prestações, pagamentos recebidos e pedidos de fatura.", false),

	ALERTS("Alertas", "Avisos da Via Media sobre a sua conta.", false),

	BLOCKS("Bloqueios", "Bloqueio ou suspensão da conta.", false);

	private final String label;

	private final String description;

	private final boolean optional;

}
