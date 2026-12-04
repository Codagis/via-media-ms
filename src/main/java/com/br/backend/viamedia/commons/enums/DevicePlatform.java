package com.br.backend.viamedia.commons.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Plataforma de um dispositivo da pessoa: usada para assinar fotografias e para enviar notificações push.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Getter
@RequiredArgsConstructor
public enum DevicePlatform implements DomainEnum {

	ANDROID("Android", "Aplicação Android.", true),

	IOS("iOS", "Aplicação iOS.", true),

	WEB("Web", "Navegador.", false);

	private final String label;

	private final String description;

	private final boolean mobile;

}
