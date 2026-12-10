package com.br.backend.viamedia.identity.dto;

import jakarta.validation.constraints.Size;

/**
 * Registo do motorista pelo link de convite da frota: o nome, o e-mail (o login), o telefone e, com carro próprio,
 * o IBAN onde recebe da frota. O comprovativo do IBAN é enviado depois de entrar. Não há senha: o motorista
 * define-a no link que recebe por e-mail. Aqui só se limitam os tamanhos: os campos obrigatórios e os formatos são
 * conferidos pelo serviço, todos de uma vez, porque o IBAN só é obrigatório com carro próprio.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 09/12/2026
 */
public record FleetDriverActivationRequest(
		@Size(max = 150, message = "O nome tem no máximo 150 caracteres.") String name,
		@Size(max = 254, message = "E-mail demasiado longo.") String email,
		@Size(max = 30, message = "Telefone inválido.") String phone,
		boolean ownCar,
		@Size(max = 42, message = "IBAN inválido.") String iban) {
}
