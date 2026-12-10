package com.br.backend.viamedia.identity.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Ativação de uma conta criada pela Via Media (ou de um instalador criado pela agência): a pessoa confirma o nome e
 * o telefone e, nas contas de empresa, completa o e-mail e a morada da empresa (na equipa da Via Media estes campos
 * não se usam). O e-mail de login é o do convite. Não há senha: define-se no link que segue por e-mail.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 09/12/2026
 */
public record AccountActivationRequest(
		@NotBlank(message = "Indique o seu nome.") @Size(max = 150, message = "O nome tem no máximo 150 caracteres.") String name,
		@NotBlank(message = "Indique o telefone.") @Pattern(regexp = "^\\+?[0-9\\s().-]{9,20}$", message = "Telefone inválido.") String phone,
		@Size(max = 254, message = "E-mail demasiado longo.") String companyEmail,
		@Size(max = 300, message = "A morada tem no máximo 300 caracteres.") String address,
		@Pattern(regexp = "^[0-9]{4}-[0-9]{3}$", message = "Use o formato 1234-567.") String postalCode,
		@Size(max = 60, message = "O distrito tem no máximo 60 caracteres.") String district,
		@Size(max = 80, message = "O concelho tem no máximo 80 caracteres.") String municipality) {
}
