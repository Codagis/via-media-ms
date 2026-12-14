package com.br.backend.viamedia.organization.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Dados da empresa que a própria conta mantém (T-01.05): nome, e-mail, morada e responsável. O NIF não muda por
 * aqui: é um dado fiscal e só muda com nova validação da Via Media.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 14/12/2026
 */
public record CompanyDataRequest(
		@NotBlank(message = "Indique o nome da empresa.") @Size(max = 200, message = "O nome tem no máximo 200 caracteres.") String name,
		@NotBlank(message = "Indique o e-mail da empresa.") @Email(message = "E-mail inválido.") @Size(max = 254, message = "E-mail demasiado longo.") String email,
		@NotBlank(message = "Indique a morada.") @Size(max = 300, message = "A morada tem no máximo 300 caracteres.") String address,
		@NotBlank(message = "Indique o código postal.") @Pattern(regexp = "^[0-9]{4}-[0-9]{3}$", message = "Use o formato 1234-567.") String postalCode,
		@NotBlank(message = "Indique o distrito.") @Size(max = 60, message = "O distrito tem no máximo 60 caracteres.") String district,
		@NotBlank(message = "Indique o concelho.") @Size(max = 80, message = "O concelho tem no máximo 80 caracteres.") String municipality,
		@NotBlank(message = "Indique o nome do responsável.") @Size(max = 150, message = "O nome tem no máximo 150 caracteres.") String managerName,
		@NotBlank(message = "Indique o e-mail do responsável.") @Email(message = "E-mail inválido.") @Size(max = 254, message = "E-mail demasiado longo.") String managerEmail,
		@NotBlank(message = "Indique o telefone.") @Pattern(regexp = "^\\+?[0-9\\s().-]{9,20}$", message = "Telefone inválido.") String managerPhone) {
}
