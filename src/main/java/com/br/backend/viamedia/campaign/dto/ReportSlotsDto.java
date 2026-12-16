package com.br.backend.viamedia.campaign.dto;

/**
 * Contagem dos carros no relatório final: contratados, instalados, concluídos e que faltaram à instalação.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 15/12/2026
 */
public record ReportSlotsDto(int contracted, int installed, int completed, int noShows) {
}
