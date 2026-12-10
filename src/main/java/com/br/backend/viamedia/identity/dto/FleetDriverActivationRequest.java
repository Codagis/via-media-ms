package com.br.backend.viamedia.identity.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Registo do motorista pelo link de convite da frota: o nome, o e-mail (o login), o telefone e, com carro próprio,
 * o IBAN onde recebe da frota. O comprovativo do IBAN é enviado depois de entrar. Não há senha: o motorista
 * define-a no link que recebe por e-mail.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 09/12/2026
 */
public record FleetDriverActivationRequest(
		@NotBlank(message = "Indique o seu nome.") @Size(max = 150, message = "O nome tem no máximo 150 caracteres.") String name,
		@NotBlank(message = "Indique o seu e-mail.") @Email(message = "E-mail inválido.") @Size(max = 254, message = "E-mail demasiado longo.") String email,
		@NotBlank(message = "Indique o telefone.") @Pattern(regexp = "^\\+?[0-9\\s().-]{9,20}$", message = "Telefone inválido.") String phone,
		boolean ownCar,
		@Size(max = 42, message = "IBAN inválido.") String iban) {
}
