package com.br.backend.viamedia.identity.service;

import com.br.backend.viamedia.commons.exception.DomainRuleViolationException;
import com.br.backend.viamedia.identity.dto.AccountClosedEvent;
import com.br.backend.viamedia.identity.entity.User;
import com.br.backend.viamedia.identity.repository.UserRepository;
import com.br.backend.viamedia.organization.enums.OrganizationType;
import com.br.backend.viamedia.organization.service.OrganizationPrivacyService;
import com.br.backend.viamedia.organization.service.OrganizationQueryService;
import com.br.backend.viamedia.security.authentication.AuthenticatedUser;
import com.br.backend.viamedia.security.keycloak.KeycloakAdminClient;
import com.br.backend.viamedia.security.keycloak.KeycloakIntegrationException;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Encerrar a conta (US-22.03), a pedido da própria pessoa:
 * <ul>
 *   <li>recusado com campanhas em curso ou pagamentos pendentes, com o motivo;</li>
 *   <li>quando é a última pessoa da organização, a conta da organização fecha com ela e contam também as campanhas e
 *   os pagamentos da organização;</li>
 *   <li>os dados pessoais são anonimizados (no motorista independente, também os da organização) e a identidade é
 *   apagada do Keycloak; o NIF, o IBAN e os pagamentos ficam 10 anos (dados fiscais);</li>
 *   <li>os documentos de identificação são apagados um ano depois pela limpeza RGPD (PA-12).</li>
 * </ul>
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 10/12/2026
 */
@Service
@RequiredArgsConstructor
public class AccountClosureService {

	private static final Logger LOGGER = LoggerFactory.getLogger(AccountClosureService.class);

	private static final String CAMPAIGNS_IN_PROGRESS = "Tem campanhas em curso: só pode encerrar a conta depois de elas terminarem ou de desistir delas.";

	private static final String PENDING_PAYMENTS = "Tem pagamentos por receber ou por pagar: só pode encerrar a conta depois de ficarem resolvidos.";

	private final UserRepository users;

	private final OrganizationQueryService organizations;

	private final OrganizationPrivacyService organizationPrivacy;

	private final KeycloakAdminClient keycloak;

	private final ApplicationEventPublisher events;

	private final TransactionTemplate transactions;

	public void close(AuthenticatedUser principal) {
		OrganizationType type = organizations.summary(principal.organizationId()).getType();
		transactions.executeWithoutResult(status -> {
			User user = users.getRequired(principal.id());
			boolean wholeOrganization = users.countOpenMembers(principal.organizationId()) == 1;
			List<String> reasons = new ArrayList<>();
			Optional.of(CAMPAIGNS_IN_PROGRESS).filter(reason -> users.hasCampaignsInProgress(principal.id(), principal.organizationId(), wholeOrganization))
					.ifPresent(reasons::add);
			Optional.of(PENDING_PAYMENTS).filter(reason -> wholeOrganization && users.hasPendingPayments(principal.organizationId()))
					.ifPresent(reasons::add);
			if (!reasons.isEmpty()) {
				throw new DomainRuleViolationException(String.join(" ", reasons));
			}
			user.close();
			users.saveAndFlush(user);
			if (wholeOrganization && type == OrganizationType.INDEPENDENT) {
				organizationPrivacy.anonymizeIndependent(principal.organizationId(), User.CLOSED_NAME, user.getEmail());
			}
			events.publishEvent(new AccountClosedEvent(principal.id(), principal.organizationId(), wholeOrganization));
		});
		deleteIdentity(principal.subject());
	}

	private void deleteIdentity(String subject) {
		try {
			keycloak.deleteUser(subject);
		}
		catch (KeycloakIntegrationException exception) {
			LOGGER.error("Conta encerrada, mas a identidade {} não foi apagada no Keycloak.", subject, exception);
		}
	}

}
