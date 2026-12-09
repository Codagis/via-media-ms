package com.br.backend.viamedia.identity.dto;

import com.br.backend.viamedia.identity.enums.SignupFunnelType;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.UUID;

/**
 * Cadastro público de uma empresa (T-00.02): o tipo (agência ou frota; a marca com contrato direto é uma agência
 * com {@code directBrand}), os dados da empresa, o responsável, o plano (só agências e marcas diretas), o aceite
 * dos termos, opcionalmente o id do registo do funil para o dar como concluído e o token do anti-bot (Cloudflare
 * Turnstile, exigido só quando está ligado). Não há senha: o responsável define-a no link de ativação que recebe
 * por e-mail.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 08/12/2026
 */
public record SignupRequest(
		@NotNull(message = "Escolha o tipo de conta.") SignupFunnelType type,
		Boolean directBrand,
		@NotBlank(message = "Indique o nome da empresa.") @Size(max = 200, message = "O nome tem no máximo 200 caracteres.") String companyName,
		@NotBlank(message = "Indique o NIF.") @Pattern(regexp = "^[0-9]{9}$", message = "O NIF tem 9 algarismos.") String nif,
		@NotBlank(message = "Indique o e-mail da empresa.") @Email(message = "E-mail inválido.") @Size(max = 254, message = "E-mail demasiado longo.") String companyEmail,
		@NotBlank(message = "Indique a morada.") @Size(max = 300, message = "A morada tem no máximo 300 caracteres.") String address,
		@NotBlank(message = "Indique o código postal.") @Pattern(regexp = "^[0-9]{4}-[0-9]{3}$", message = "Use o formato 1234-567.") String postalCode,
		@NotBlank(message = "Indique o distrito.") @Size(max = 60, message = "O distrito tem no máximo 60 caracteres.") String district,
		@NotBlank(message = "Indique o concelho.") @Size(max = 80, message = "O concelho tem no máximo 80 caracteres.") String municipality,
		@NotBlank(message = "Indique o nome do responsável.") @Size(max = 150, message = "O nome tem no máximo 150 caracteres.") String name,
		@NotBlank(message = "Indique o e-mail do responsável.") @Email(message = "E-mail inválido.") @Size(max = 254, message = "E-mail demasiado longo.") String email,
		@NotBlank(message = "Indique o telefone.") @Pattern(regexp = "^\\+?[0-9\\s().-]{9,20}$", message = "Telefone inválido.") String phone,
		UUID planId,
		@AssertTrue(message = "Aceite os termos de uso e a política de privacidade para continuar.") boolean acceptedTerms,
		UUID trackId,
		@Size(max = 2048, message = "Token de verificação inválido.") String captchaToken) {
}
