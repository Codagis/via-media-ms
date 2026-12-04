package com.br.backend.viamedia.security.enums;

import com.br.backend.viamedia.commons.enums.DomainEnum;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Ação que o Keycloak obriga a pessoa a concluir no próximo login (ou pelo link enviado por e-mail).
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Getter
@RequiredArgsConstructor
public enum KeycloakRequiredAction implements DomainEnum {

	VERIFY_EMAIL("Confirmar e-mail", "A pessoa confirma que o e-mail lhe pertence."),

	UPDATE_PASSWORD("Definir palavra-passe", "A pessoa define a palavra-passe, de acordo com a política do realm."),

	CONFIGURE_TOTP("Configurar segundo fator", "A pessoa associa uma aplicação autenticadora (TOTP) à conta.");

	private final String label;

	private final String description;

}
