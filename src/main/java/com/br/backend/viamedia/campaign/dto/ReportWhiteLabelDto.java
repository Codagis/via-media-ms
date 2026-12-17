package com.br.backend.viamedia.campaign.dto;

/**
 * Marca branca da empresa de publicidade aplicada ao relatório: o link temporário do logótipo e as cores, todos opcionais.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 15/12/2026
 */
public record ReportWhiteLabelDto(String logoUrl, String primaryColor, String secondaryColor) {
}
