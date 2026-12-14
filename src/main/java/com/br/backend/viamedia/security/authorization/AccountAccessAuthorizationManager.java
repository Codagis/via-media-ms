package com.br.backend.viamedia.security.authorization;

import com.br.backend.viamedia.security.authentication.AuthenticatedUser;
import com.br.backend.viamedia.security.authentication.UserAuthenticationToken;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpMethod;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.authorization.AuthorizationManager;
import org.springframework.security.authorization.AuthorizationResult;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.access.intercept.RequestAuthorizationContext;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.util.matcher.OrRequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcher;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.Set;
import java.util.function.Supplier;

/**
 * Regra de acesso comum a todos os pedidos autenticados:
 * <ul>
 * <li>quem tem o segundo fator ativo (ou é da equipa da Via Media) só passa com um token que o prove;
 * sem ele só acede ao próprio perfil e às definições de segurança;</li>
 * <li>uma conta bloqueada só consulta (GET), trata do próprio perfil e segurança e marca as suas notificações como
 * lidas.</li>
 * </ul>
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Component
public class AccountAccessAuthorizationManager implements AuthorizationManager<RequestAuthorizationContext> {

	private static final AuthorizationDecision GRANTED = new AuthorizationDecision(true);

	private static final AuthorizationDecision DENIED = new AuthorizationDecision(false);

	private static final Set<String> READ_ONLY_METHODS = Set.of(HttpMethod.GET.name(), HttpMethod.HEAD.name(), HttpMethod.OPTIONS.name());

	private static final RequestMatcher SELF_SERVICE = new OrRequestMatcher(
			PathPatternRequestMatcher.pathPattern("/api/v1/me"),
			PathPatternRequestMatcher.pathPattern("/api/v1/me/**"));

	private static final RequestMatcher NOTIFICATIONS = PathPatternRequestMatcher.pathPattern("/api/v1/notifications/**");

	@Override
	public AuthorizationResult authorize(Supplier<? extends Authentication> authentication, RequestAuthorizationContext context) {
		return Optional.ofNullable(authentication.get())
				.filter(UserAuthenticationToken.class::isInstance)
				.map(UserAuthenticationToken.class::cast)
				.map(token -> decide(token.getPrincipal(), context.getRequest()))
				.orElse(DENIED);
	}

	private static AuthorizationResult decide(AuthenticatedUser user, HttpServletRequest request) {
		boolean selfService = SELF_SERVICE.matches(request);
		if (user.mfaRequired() && !user.mfaVerified() && !selfService) {
			return AccessRestriction.MFA_REQUIRED;
		}
		boolean allowedWhileBlocked = selfService || NOTIFICATIONS.matches(request) || READ_ONLY_METHODS.contains(request.getMethod());
		if (!user.status().isOperationAllowed() && !allowedWhileBlocked) {
			return AccessRestriction.ACCOUNT_BLOCKED;
		}
		return GRANTED;
	}

}
