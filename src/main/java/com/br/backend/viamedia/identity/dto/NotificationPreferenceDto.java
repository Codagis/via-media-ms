package com.br.backend.viamedia.identity.dto;

import com.br.backend.viamedia.identity.enums.NotificationTopic;

/**
 * Um tipo de aviso nas preferências de notificação: se está ligado e se a pessoa o pode desligar ({@code optional}).
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 10/12/2026
 */
public record NotificationPreferenceDto(NotificationTopic code, String label, String description, boolean optional, boolean enabled) {

	public static NotificationPreferenceDto of(NotificationTopic topic, boolean enabled) {
		return new NotificationPreferenceDto(topic, topic.getLabel(), topic.getDescription(), topic.isOptional(), enabled);
	}

}
