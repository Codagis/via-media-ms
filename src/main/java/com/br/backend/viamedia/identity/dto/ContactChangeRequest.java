package com.br.backend.viamedia.identity.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Edição dos dados de contacto no perfil: o nome (até 150 caracteres) e o telefone com o indicativo e um número de
 * 9 a 12 algarismos que não começa por 0 (por exemplo {@code +351 912345678}). O e-mail muda pelo Keycloak e o NIF e o
 * IBAN não mudam por aqui.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 10/12/2026
 */
public record ContactChangeRequest(
		@NotBlank(message = "Indique o nome.") @Size(max = 150, message = "O nome tem no máximo 150 caracteres.") String name,
		@NotBlank(message = "Indique o telefone.")
		@Pattern(regexp = "^\\+[1-9][0-9]{0,2} ?[1-9][0-9]{8,11}$", message = "Telefone inválido: indique o indicativo e um número de 9 a 12 algarismos.")
		String phone) {
}
