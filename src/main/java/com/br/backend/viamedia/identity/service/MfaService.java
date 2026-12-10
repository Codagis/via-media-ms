package com.br.backend.viamedia.identity.service;

import com.br.backend.viamedia.identity.dto.MfaStatusDto;
import com.br.backend.viamedia.identity.entity.User;
import com.br.backend.viamedia.identity.repository.UserRepository;
import com.br.backend.viamedia.security.authentication.AuthenticatedUser;
import com.br.backend.viamedia.security.authentication.StepUpRequiredException;
import com.br.backend.viamedia.security.config.SecurityProperties;
import com.br.backend.viamedia.security.dto.KeycloakUserRepresentation;
import com.br.backend.viamedia.security.enums.KeycloakRequiredAction;
import com.br.backend.viamedia.security.keycloak.KeycloakAdminClient;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Segundo fator de autenticação escolhido por cada pessoa.
 * <ul>
 * <li><b>Ligar:</b> o Keycloak passa a exigir a configuração do TOTP no próximo login e, a partir daí,
 * pede o código em todos os logins; a API exige tokens que o provem.</li>
 * <li><b>Desligar:</b> só com um login recente feito com o segundo fator (step-up); apaga as
 * credenciais TOTP e termina todas as sessões. A equipa da Via Media não pode desligar.</li>
 * </ul>
 * As chamadas ao Keycloak ficam fora das transações e a ordem das operações garante que uma falha deixa
 * sempre a conta no estado mais seguro.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Service
@RequiredArgsConstructor
public class MfaService {

	private final UserRepository users;

	private final KeycloakAdminClient keycloak;

	private final SecurityProperties security;

	private final TransactionTemplate transactions;

	public MfaStatusDto status(AuthenticatedUser principal) {
		User user = users.getRequired(principal.id());
		KeycloakUserRepresentation identity = keycloak.getUser(principal.subject());
		return new MfaStatusDto(
				user.isMfaEnabled(),
				user.requiresMfa(),
				keycloak.hasOneTimePassword(principal.subject()),
				identity.pendingActions().contains(KeycloakRequiredAction.CONFIGURE_TOTP.name()),
				principal.mfaVerified(),
				user.getMfaChangedAt());
	}

	public MfaStatusDto change(AuthenticatedUser principal, boolean enabled) {
		if (enabled) {
			enable(principal);
			return status(principal);
		}
		disable(principal);
		return status(principal);
	}

	private void enable(AuthenticatedUser principal) {
		if (!keycloak.hasOneTimePassword(principal.subject())) {
			keycloak.requireAction(principal.subject(), KeycloakRequiredAction.CONFIGURE_TOTP);
		}
		transactions.executeWithoutResult(status -> users.getRequired(principal.id()).enableMfa());
	}

	/**
	 * Primeiro a regra da equipa da Via Media (422, mesmo sem login recente), depois o login recente com o código
	 * (401 step_up_required).
	 */
	private void disable(AuthenticatedUser principal) {
		users.getRequired(principal.id()).requireOptionalMfa();
		requireRecentSecondFactor(principal);
		transactions.executeWithoutResult(status -> users.getRequired(principal.id()).disableMfa());
		keycloak.cancelAction(principal.subject(), KeycloakRequiredAction.CONFIGURE_TOTP);
		keycloak.removeOneTimePasswords(principal.subject());
		keycloak.logout(principal.subject());
	}

	private void requireRecentSecondFactor(AuthenticatedUser principal) {
		if (!principal.mfaVerified() || !principal.authenticatedWithin(security.stepUpMaxAge())) {
			throw new StepUpRequiredException("Para desligar o segundo fator, entre novamente com o código da aplicação autenticadora.");
		}
	}

}
