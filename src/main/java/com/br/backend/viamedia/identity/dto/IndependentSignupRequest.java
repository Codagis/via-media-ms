package com.br.backend.viamedia.identity.dto;

import com.br.backend.viamedia.fleet.dto.VehicleDataRequest;
import com.br.backend.viamedia.organization.enums.VatRegime;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.UUID;

/**
 * Cadastro público do motorista independente (T-00.03): dados pessoais, NIF de pessoa, regime de IVA, IBAN, primeiro
 * veículo e aceite dos termos. Sem senha (definida pelo e-mail de ativação) e sem ficheiros: o comprovativo do IBAN e
 * os documentos são enviados depois de entrar.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 10/12/2026
 */
public record IndependentSignupRequest(
		@NotBlank(message = "Indique o nome.") @Size(max = 150, message = "O nome tem no máximo 150 caracteres.") String name,
		@NotBlank(message = "Indique o e-mail.") @Email(message = "E-mail inválido.") @Size(max = 254, message = "E-mail demasiado longo.") String email,
		@NotBlank(message = "Indique o telefone.") @Pattern(regexp = "^\\+?[0-9\\s().-]{9,20}$", message = "Telefone inválido.") String phone,
		@NotBlank(message = "Indique o NIF.") @Pattern(regexp = "^[0-9]{9}$", message = "O NIF tem 9 algarismos.") String nif,
		@NotNull(message = "Escolha o regime de IVA.") VatRegime vatRegime,
		@NotBlank(message = "Indique o IBAN.") @Size(max = 42, message = "IBAN inválido: confira as letras e os algarismos.") String iban,
		@NotNull(message = "Indique o primeiro veículo.") @Valid VehicleDataRequest vehicle,
		@AssertTrue(message = "Aceite os termos de uso e a política de privacidade para continuar.") boolean acceptedTerms,
		UUID trackId,
		@Size(max = 2048, message = "Token de verificação inválido.") String captchaToken) {
}
