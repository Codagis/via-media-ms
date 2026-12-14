package com.br.backend.viamedia.identity.dto;

import com.br.backend.viamedia.identity.enums.UserRole;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Convite de uma pessoa para a empresa de quem convida: o nome, o e-mail e o nível de acesso. A empresa vem sempre da
 * sessão. A senha nunca passa pela API; a pessoa define-a no Keycloak pelo link enviado por e-mail.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 14/12/2026
 */
public record CompanyMemberInvitationRequest(
		@NotBlank @Size(max = 150) String name,
		@NotBlank @Email @Size(max = 254) String email,
		@NotNull UserRole role) {

}
