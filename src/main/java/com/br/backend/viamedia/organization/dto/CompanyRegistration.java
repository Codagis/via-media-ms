package com.br.backend.viamedia.organization.dto;

import com.br.backend.viamedia.commons.vo.ContactPerson;
import com.br.backend.viamedia.commons.vo.EmailAddress;
import com.br.backend.viamedia.commons.vo.PostalAddress;
import com.br.backend.viamedia.commons.vo.TaxNumber;
import com.br.backend.viamedia.organization.enums.OrganizationType;

import java.util.Optional;
import java.util.UUID;

/**
 * Dados de uma empresa que se regista sozinha (agência, marca direta ou frota): tipo, nome, NIF, e-mail,
 * morada, responsável, se é uma marca com contrato direto e o plano escolhido (só empresas de publicidade).
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 08/12/2026
 */
public record CompanyRegistration(
		OrganizationType type,
		String name,
		TaxNumber taxNumber,
		EmailAddress email,
		PostalAddress address,
		ContactPerson manager,
		boolean directBrand,
		Optional<UUID> planId) {
}
