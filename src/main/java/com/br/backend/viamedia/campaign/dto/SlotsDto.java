package com.br.backend.viamedia.campaign.dto;

/**
 * Vagas da campanha no painel: as contratadas e os totais de todas as zonas.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 15/12/2026
 */
public record SlotsDto(
		int contracted,
		int reserved,
		int confirmed,
		int installed,
		int active,
		int pending,
		int noShows,
		int released) {
}
