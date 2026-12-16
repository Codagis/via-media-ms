package com.br.backend.viamedia.campaign.dto;

import com.br.backend.viamedia.campaign.enums.ApplicationType;
import com.br.backend.viamedia.campaign.enums.CampaignStatus;
import com.br.backend.viamedia.commons.enums.VehicleCategory;
import com.fasterxml.jackson.annotation.JsonInclude;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Dados da campanha no relatório final. O valor mensal por carro só existe na versão da empresa de publicidade: na da marca o campo não vem na resposta.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 15/12/2026
 */
public record ReportCampaignDto(
		UUID id,
		String title,
		String advertiserName,
		String agencyName,
		CampaignStatus status,
		LocalDate startsOn,
		LocalDate endsOn,
		Instant completedAt,
		List<VehicleCategory> categories,
		List<ApplicationType> applicationTypes,
		List<String> zones,
		@JsonInclude(JsonInclude.Include.NON_NULL) BigDecimal monthlyAmount) {
}
