package com.br.backend.viamedia.identity.dto;

import com.br.backend.viamedia.identity.enums.UserRole;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.Set;
import java.util.UUID;

/**
 * Pedido da administração para criar uma pessoa: a conta, o nome, o e-mail e os níveis de acesso. A palavra-passe nunca passa pela API; a pessoa define-a no Keycloak pelo link enviado por e-mail.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
public record CreateUserRequest(
		@NotNull UUID organizationId,
		@NotBlank @Size(max = 150) String name,
		@NotBlank @Email @Size(max = 254) String email,
		@NotEmpty Set<UserRole> roles) {

}
