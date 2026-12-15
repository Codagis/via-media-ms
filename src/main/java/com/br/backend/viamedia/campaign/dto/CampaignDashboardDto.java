package com.br.backend.viamedia.campaign.dto;

import java.math.BigDecimal;
import java.util.List;

/**
 * Painel da campanha para a empresa de publicidade (T-02.03): a campanha com o contrato, as vagas por zona, o funil, as confirmações, os quilómetros (só com a função Quilómetros no plano), os danos, os incidentes, a atividade e os recibos. Nunca traz o nome nem o contacto dos motoristas.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 15/12/2026
 */
public record CampaignDashboardDto(
		CampaignDto campaign,
		boolean kmTracking,
		String kmTrackingNotice,
		SlotsDto slots,
		List<ZoneSlotsRowDto> zones,
		ParticipationRowDto participation,
		ConfirmationSummaryDto confirmation,
		BigDecimal kmTotal,
		List<KmByDayRowDto> kmByDay,
		List<KmByPlateRowDto> kmByPlate,
		long daysTotal,
		long daysRemaining,
		List<DamageDto> damages,
		List<IncidentRowDto> incidents,
		List<CampaignEventRowDto> events,
		List<ReceiptRowDto> receipts) {
}
