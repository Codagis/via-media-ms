package com.br.backend.viamedia.identity.dto;

import java.time.Instant;

/**
 * Estado do segundo fator da pessoa: se o escolheu, se é obrigatório para ela, se já o configurou no Keycloak, se a configuração está pendente para o próximo login e se a sessão atual o usou.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
public record MfaStatusDto(boolean enabled, boolean required, boolean configured, boolean pendingSetup, boolean verifiedInCurrentSession,
		Instant changedAt) {

}
