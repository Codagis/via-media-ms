package com.br.backend.viamedia.organization.enums;

import com.br.backend.viamedia.commons.enums.DomainEnum;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * O que uma conta ainda tem de enviar para a Via Media a poder validar: o IBAN e o seu comprovativo (quem recebe
 * pagamentos), os documentos da empresa ou do motorista independente e o certificado de matrícula de cada veículo.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 10/12/2026
 */
@Getter
@RequiredArgsConstructor
public enum AccountRequirement implements DomainEnum {

	IBAN("IBAN", "Indique o IBAN onde recebe os pagamentos."),

	IBAN_PROOF("Comprovativo do IBAN", "Envie o comprovativo bancário do IBAN indicado."),

	CITIZEN_CARD("Cartão de Cidadão", "Envie a frente e o verso do seu Cartão de Cidadão."),

	COMPANY_CERTIFICATE("Certidão permanente", "Envie a certidão permanente da empresa."),

	MANAGER_ID("Documento do gerente", "Envie o documento de identificação do gerente da empresa."),

	VEHICLE_REGISTRATION("Certificado de matrícula", "Envie a frente e o verso do certificado de matrícula do veículo.");

	private final String label;

	private final String description;

}
