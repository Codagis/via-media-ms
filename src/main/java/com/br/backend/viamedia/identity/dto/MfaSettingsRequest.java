package com.br.backend.viamedia.identity.dto;

import jakarta.validation.constraints.NotNull;

/**
 * Escolha da pessoa sobre o segundo fator de autenticação: ligar ou desligar.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
public record MfaSettingsRequest(@NotNull Boolean enabled) {

}
