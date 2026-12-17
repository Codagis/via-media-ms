package com.br.backend.viamedia.campaign.dto;

import com.br.backend.viamedia.campaign.enums.ApplicationType;
import com.br.backend.viamedia.campaign.enums.CampaignAudience;
import com.br.backend.viamedia.campaign.enums.CampaignStatus;
import com.br.backend.viamedia.campaign.enums.PaymentResponsibility;
import com.br.backend.viamedia.campaign.enums.VinylSize;
import com.br.backend.viamedia.commons.enums.VehicleCategory;
import com.br.backend.viamedia.organization.enums.DamagePolicy;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Campanha vista pela empresa de publicidade dona dela (T-02.02): os dados do formulário, as vagas, o orçamento
 * calculado, o estado e, depois de publicada, o plano congelado e o snapshot do contrato com o hash SHA-256.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 15/12/2026
 */
public record CampaignDto(
		UUID id,
		UUID agencyOrgId,
		String agencyName,
		UUID advertiserOrgId,
		String advertiserName,
		String title,
		UUID logoFileId,
		String logoUrl,
		BigDecimal monthlyAmount,
		BigDecimal amountPerVehicle,
		PaymentPlanDto paymentPlan,
		PaymentResponsibility paymentBy,
		LocalDate startsOn,
		LocalDate endsOn,
		int vehiclesRequired,
		int vehiclesConfirmed,
		List<CampaignZoneDto> zones,
		List<VehicleCategory> categories,
		CampaignAudience audience,
		List<ApplicationType> applicationTypes,
		List<String> interiorItems,
		VinylSize vinylSize,
		Integer minDailyKm,
		ScheduledPlaceDto installation,
		ScheduledPlaceDto removal,
		boolean removalByInstaller,
		String removalConditions,
		Short claimDays,
		DamagePolicy damagePolicy,
		List<String> installRules,
		String conditions,
		CampaignStatus status,
		boolean enrollmentClosed,
		String planName,
		BigDecimal planFeePerVehicle,
		boolean noShowChecks,
		PricingQuoteDto quote,
		ContractSnapshotDto snapshot,
		Instant createdAt,
		Instant publishedAt,
		long version) {

}

