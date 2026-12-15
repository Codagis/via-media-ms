package com.br.backend.viamedia.campaign.dto;

import com.br.backend.viamedia.campaign.enums.ZoneScope;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * Zona da campanha com a quantidade de carros: o país inteiro ({@code NATIONAL}), um distrito com concelhos
 * excluídos ({@code DISTRICT}) ou um concelho ({@code MUNICIPALITY}).
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 15/12/2026
 */
public record CampaignZoneRequest(
		@NotNull(message = "Escolha o âmbito da zona.") ZoneScope scope,
		@Size(max = 60, message = "O distrito tem no máximo 60 caracteres.") String district,
		@Size(max = 80, message = "O concelho tem no máximo 80 caracteres.") String municipality,
		@NotNull(message = "Indique quantos carros quer em cada zona.") @Positive(message = "Indique quantos carros quer em cada zona.") Integer vehicles,
		List<@NotBlank @Size(max = 80) String> excluded) {
}
