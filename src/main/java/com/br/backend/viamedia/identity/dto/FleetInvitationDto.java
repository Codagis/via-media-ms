package com.br.backend.viamedia.identity.dto;

/**
 * O que o ecrã mostra ao abrir o link de convite de uma frota: o nome da frota e o e-mail para onde o convite
 * seguiu (vazio quando o link foi partilhado por outro meio, como o WhatsApp).
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 09/12/2026
 */
public record FleetInvitationDto(String fleetName, String contact) {
}
