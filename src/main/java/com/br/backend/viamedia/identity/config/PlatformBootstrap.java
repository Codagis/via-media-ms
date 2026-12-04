package com.br.backend.viamedia.identity.config;

import com.br.backend.viamedia.commons.vo.EmailAddress;
import com.br.backend.viamedia.commons.vo.TaxNumber;
import com.br.backend.viamedia.identity.dto.CreateUserRequest;
import com.br.backend.viamedia.identity.enums.UserRole;
import com.br.backend.viamedia.identity.repository.UserRepository;
import com.br.backend.viamedia.identity.service.UserProvisioningService;
import com.br.backend.viamedia.organization.entity.Organization;
import com.br.backend.viamedia.organization.repository.OrganizationRepository;
import com.br.backend.viamedia.security.keycloak.KeycloakIntegrationException;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.Set;
import java.util.UUID;

/**
 * Prepara o primeiro acesso quando ainda não há administração: cria a conta da plataforma e o primeiro
 * administrador, com identidade no Keycloak (ou adotando a que já exista com o mesmo e-mail). A pessoa
 * recebe por e-mail o link para confirmar o endereço, definir a palavra-passe e configurar o TOTP.
 * Desligado por omissão; não faz nada quando já existe um administrador.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Component
@RequiredArgsConstructor
@EnableConfigurationProperties(BootstrapProperties.class)
@ConditionalOnBooleanProperty("via-media.bootstrap.enabled")
public class PlatformBootstrap implements ApplicationRunner {

	private static final Logger LOGGER = LoggerFactory.getLogger(PlatformBootstrap.class);

	private final BootstrapProperties properties;

	private final UserRepository users;

	private final OrganizationRepository organizations;

	private final UserProvisioningService provisioning;

	private final TransactionTemplate transactions;

	@Override
	public void run(ApplicationArguments arguments) {
		if (users.existsWithRole(UserRole.PLATFORM_ADMIN)) {
			return;
		}
		UUID platformId = organizations.findPlatformId().orElseGet(this::registerPlatform);
		try {
			provisioning.createAdoptingExistingIdentity(new CreateUserRequest(platformId, properties.adminName(), properties.adminEmail(),
					Set.of(UserRole.PLATFORM_ADMIN)));
			LOGGER.info("Administrador da plataforma criado; o link de ativação foi enviado para o e-mail configurado.");
		}
		catch (KeycloakIntegrationException exception) {
			LOGGER.error("Não foi possível criar o administrador da plataforma no Keycloak; nova tentativa no próximo arranque.", exception);
		}
	}

	private UUID registerPlatform() {
		return transactions.execute(status -> organizations.save(Organization.registerPlatform(properties.organizationName(),
				TaxNumber.of(properties.organizationTaxNumber()), EmailAddress.of(properties.organizationEmail()))).getId());
	}

}
