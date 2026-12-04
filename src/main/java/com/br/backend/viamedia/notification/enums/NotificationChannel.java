package com.br.backend.viamedia.notification.enums;

import com.br.backend.viamedia.commons.enums.DomainEnum;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Canal de entrega de uma notificação, além da caixa de notificações na aplicação.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Getter
@RequiredArgsConstructor
public enum NotificationChannel implements DomainEnum {

	EMAIL("E-mail", "Mensagem de correio eletrónico."),

	PUSH("Push", "Notificação push no telemóvel ou no navegador.");

	private final String label;

	private final String description;

}
