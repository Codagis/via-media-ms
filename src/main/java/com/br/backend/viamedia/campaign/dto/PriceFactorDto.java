package com.br.backend.viamedia.campaign.dto;

/**
 * Linha do detalhe do cálculo do preço (por exemplo «Fator cidade», «×1.15»).
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 15/12/2026
 */
public record PriceFactorDto(String label, String value) {
}
