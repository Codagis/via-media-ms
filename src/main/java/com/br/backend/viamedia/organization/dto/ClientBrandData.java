package com.br.backend.viamedia.organization.dto;

import com.br.backend.viamedia.commons.vo.ContactPerson;
import com.br.backend.viamedia.commons.vo.EmailAddress;
import com.br.backend.viamedia.commons.vo.PostalAddress;
import com.br.backend.viamedia.commons.vo.TaxNumber;

/**
 * Dados de uma marca cliente já validados (T-02.05): nome, NIF, e-mail (o acesso do utilizador da marca), morada
 * (opcional) e pessoa de contacto.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 19/12/2026
 */
public record ClientBrandData(String name, TaxNumber taxNumber, EmailAddress email, PostalAddress address, ContactPerson manager) {
}
