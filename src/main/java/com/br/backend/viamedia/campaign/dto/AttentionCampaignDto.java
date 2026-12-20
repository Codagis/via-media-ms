package com.br.backend.viamedia.campaign.dto;

import com.br.backend.viamedia.campaign.enums.CampaignStatus;
import lombok.Data;

import java.time.LocalDate;
import java.util.UUID;

/**
 * Campanha em curso que precisa de atenção da empresa de publicidade: vagas por preencher, carros sem resposta à
 * confirmação ou incidentes abertos.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 20/12/2026
 */
@Data
public class AttentionCampaignDto {

	private UUID id;

	private String title;

	private String advertiserName;

	private CampaignStatus status;

	private LocalDate startsOn;

	private int openSlots;

	private int unanswered;

	private int openIncidents;

}
