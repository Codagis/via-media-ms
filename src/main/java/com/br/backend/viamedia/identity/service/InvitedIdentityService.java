package com.br.backend.viamedia.identity.service;

import com.br.backend.viamedia.commons.vo.EmailAddress;
import com.br.backend.viamedia.security.dto.KeycloakUserRepresentation;
import com.br.backend.viamedia.security.enums.KeycloakRequiredAction;
import com.br.backend.viamedia.security.keycloak.KeycloakAdminClient;
import com.br.backend.viamedia.security.keycloak.KeycloakIntegrationException;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Identidade no Keycloak de quem se regista por convite ou no cadastro do motorista independente: cria a pessoa sem
 * senha (com a confirmação do e-mail e a definição da senha por fazer), envia o e-mail com o link para o fazer e apaga a identidade quando a gravação na
 * base falha. Uma falha no envio do e-mail fica no log: a conta fica criada e o e-mail pode ser reenviado.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 09/12/2026
 */
@Service
@RequiredArgsConstructor
public class InvitedIdentityService {

	private static final Logger LOGGER = LoggerFactory.getLogger(InvitedIdentityService.class);

	private static final List<KeycloakRequiredAction> ACTIVATION = List.of(KeycloakRequiredAction.VERIFY_EMAIL, KeycloakRequiredAction.UPDATE_PASSWORD);

	private final KeycloakAdminClient keycloak;

	public String create(String name, EmailAddress email) {
		return keycloak.createUser(KeycloakUserRepresentation.newUser(email.value(), name, ACTIVATION));
	}

	public void sendActivation(String subject) {
		try {
			keycloak.sendActionsEmail(subject, ACTIVATION);
		}
		catch (KeycloakIntegrationException exception) {
			LOGGER.warn("O registo foi gravado mas o e-mail de ativação falhou; pode ser reenviado.", exception);
		}
	}

	public void discard(String subject) {
		try {
			keycloak.deleteUser(subject);
		}
		catch (KeycloakIntegrationException exception) {
			LOGGER.error("Identidade órfã no Keycloak após falha ao gravar o registo: {}", subject, exception);
		}
	}

}
