package com.br.backend.viamedia.campaign.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/**
 * Relatório final da campanha (T-02.04): os carros contratados, instalados e concluídos com as matrículas, as fotos da instalação, os quilómetros totais e por matrícula, os concelhos percorridos, os dias de campanha, os no-shows e os incidentes. É igual para a empresa de publicidade e para a marca, exceto os valores, que só a empresa de publicidade recebe; nunca identifica frotas nem motoristas.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 15/12/2026
 */
public record CampaignReportDto(
		ReportCampaignDto campaign,
		ReportWhiteLabelDto whiteLabel,
		boolean kmTracking,
		String kmTrackingNotice,
		ReportSlotsDto slots,
		long campaignDays,
		BigDecimal kmTotal,
		List<ReportVehicleDto> vehicles,
		List<KmByMunicipalityRowDto> municipalities,
		List<String> noShows,
		List<IncidentRowDto> incidents,
		Instant generatedAt) {
}
