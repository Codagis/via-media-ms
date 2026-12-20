package com.br.backend.viamedia.campaign.dto;

import java.util.List;

/**
 * Painel geral da empresa de publicidade (T-02.08): taxa de no-show em percentagem (uma casa decimal), tempo médio para
 * preencher as vagas em horas ({@code null} sem campanhas preenchidas), carros a rodar, km acumulados (zero sem a
 * função Quilómetros no plano, indicado em {@code kmTracking}) e as campanhas que precisam de atenção.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 20/12/2026
 */
public record AgencyOverviewDto(double noShowRate, Long avgFillHours, long activeVehicles, long kmTotal, boolean kmTracking,
		List<AttentionCampaignDto> attention) {
}
