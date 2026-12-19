package com.br.backend.viamedia.identity.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Marca cliente que a agência regista ou corrige (T-02.05). Obrigatórios: nome, NIF e e-mail (o e-mail é o acesso do
 * utilizador da marca, que recebe o convite de ativação). A morada é opcional, mas vem completa; sem nome do contacto,
 * o utilizador da marca fica com o nome da marca.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 19/12/2026
 */
public record AgencyClientRequest(
		@NotBlank(message = "Indique o nome da marca.") @Size(max = 200, message = "O nome tem no máximo 200 caracteres.") String name,
		@NotBlank(message = "Indique o NIF.") String nif,
		@NotBlank(message = "Indique o e-mail.") @Email(message = "E-mail inválido.") @Size(max = 254, message = "E-mail demasiado longo.") String email,
		@Size(max = 300, message = "A morada tem no máximo 300 caracteres.") String address,
		@Pattern(regexp = "^$|^[0-9]{4}-[0-9]{3}$", message = "Use o formato 1234-567.") String postalCode,
		@Size(max = 60, message = "O distrito tem no máximo 60 caracteres.") String district,
		@Size(max = 80, message = "O concelho tem no máximo 80 caracteres.") String municipality,
		@Size(max = 150, message = "O nome tem no máximo 150 caracteres.") String managerName,
		@Pattern(regexp = "^$|^\\+?[0-9\\s().-]{9,20}$", message = "Telefone inválido.") String managerPhone) {
}
