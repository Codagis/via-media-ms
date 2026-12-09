package com.br.backend.viamedia.identity.dto;

import com.br.backend.viamedia.organization.enums.AccountApproval;

import java.util.UUID;

/**
 * Resultado do cadastro: a conta criada, ainda por validar pela Via Media, e o e-mail para onde seguiu o link
 * de ativação (confirmar o e-mail e definir a senha).
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 08/12/2026
 */
public record SignupDto(
		UUID organizationId,
		AccountApproval approval,
		String activationEmail) {
}
