package com.br.backend.viamedia.campaign.dto;

import com.br.backend.viamedia.campaign.enums.CampaignStatus;
import lombok.Data;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Linha da lista de campanhas da empresa de publicidade (T-02.01): a marca, o título, as datas, o estado e as vagas
 * reservadas sobre o total.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 15/12/2026
 */
@Data
public class CampaignSummaryDto {

	private UUID id;

	private UUID advertiserOrgId;

	private String advertiserName;

	private String title;

	private String logoUrl;

	private String brandColor;

	private LocalDate startsOn;

	private LocalDate endsOn;

	private CampaignStatus status;

	private int vehiclesRequired;

	private int vehiclesConfirmed;

	private BigDecimal monthlyAmount;

	private Instant createdAt;

	private Instant publishedAt;

}
