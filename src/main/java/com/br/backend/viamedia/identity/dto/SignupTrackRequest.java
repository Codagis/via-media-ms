package com.br.backend.viamedia.identity.dto;

import com.br.backend.viamedia.identity.enums.SignupFunnelType;
import com.br.backend.viamedia.identity.enums.SignupStep;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

/**
 * Passo do funil de cadastro: sem {@code id} começa um registo novo; com {@code id} regista que esse registo
 * parou num erro (e em que parte do formulário). A conclusão é registada pelo próprio cadastro.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 08/12/2026
 */
public record SignupTrackRequest(
		UUID id,
		@NotNull(message = "Indique o tipo de registo.") SignupFunnelType type,
		SignupStep step,
		@Size(max = 80, message = "O grupo de erro tem no máximo 80 caracteres.") String errorGroup) {
}
