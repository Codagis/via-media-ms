package com.br.backend.viamedia.campaign.dto;

import java.time.Instant;
import lombok.Data;

/**
 * Evento da atividade de uma campanha (cancelamento, carro retirado, ...).
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 15/12/2026
 */
@Data
public class CampaignEventRowDto {

	private Instant at;

	private String type;

	private String message;

}
