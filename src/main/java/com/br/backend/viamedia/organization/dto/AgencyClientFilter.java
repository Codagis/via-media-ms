package com.br.backend.viamedia.organization.dto;

import com.br.backend.viamedia.organization.enums.AccountApproval;

/**
 * Filtros da lista de marcas clientes da agência (T-02.05): texto no nome, no NIF ou no e-mail e estado da validação.
 * Os dois são opcionais.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 19/12/2026
 */
public record AgencyClientFilter(String text, AccountApproval approval) {
}
