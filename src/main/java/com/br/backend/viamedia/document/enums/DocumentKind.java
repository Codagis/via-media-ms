package com.br.backend.viamedia.document.enums;

import com.br.backend.viamedia.commons.enums.DomainEnum;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Tipo de documento pedido no registo de pessoas, empresas e veículos.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Getter
@RequiredArgsConstructor
public enum DocumentKind implements DomainEnum {

	VEHICLE_REGISTRATION("Certificado de matrícula", "Documento único automóvel da viatura."),

	CITIZEN_CARD("Cartão de cidadão", "Documento de identificação da pessoa."),

	COMPANY_CERTIFICATE("Certidão permanente", "Certidão do registo comercial da empresa."),

	MANAGER_ID("Identificação do gerente", "Documento de identificação do gerente da empresa.");

	private final String label;

	private final String description;

}
