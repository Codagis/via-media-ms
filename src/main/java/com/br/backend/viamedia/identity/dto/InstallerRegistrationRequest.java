package com.br.backend.viamedia.identity.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Registo de um instalador pela empresa de publicidade (T-02.06). Basta o NIF quando o instalador já existe; para um
 * instalador novo vêm também o nome da empresa e o nome, o e-mail e o telefone da pessoa que recebe o convite.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 19/12/2026
 */
public record InstallerRegistrationRequest(
		@NotBlank(message = "Indique o NIF.") String nif,
		@Size(max = 200, message = "O nome da empresa tem no máximo 200 caracteres.") String companyName,
		@Size(max = 150, message = "O nome tem no máximo 150 caracteres.") String name,
		@Size(max = 254, message = "E-mail demasiado longo.") String email,
		@Size(max = 20, message = "Telefone inválido.") String phone) {
}
