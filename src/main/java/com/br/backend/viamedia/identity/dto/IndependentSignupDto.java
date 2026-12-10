package com.br.backend.viamedia.identity.dto;

import com.br.backend.viamedia.organization.enums.AccountApproval;

import java.util.UUID;

/**
 * Resultado do cadastro do motorista independente: a conta por validar, o e-mail para onde foi o link de definir a
 * senha, o veículo registado (para enviar o certificado de matrícula depois de entrar) e, se o modelo não estava na
 * lista, o pedido de inclusão criado.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 10/12/2026
 */
public record IndependentSignupDto(UUID organizationId, AccountApproval approval, String activationEmail, UUID vehicleId, UUID modelRequestId) {
}
