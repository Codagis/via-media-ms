package com.br.backend.viamedia.campaign.dto;

import java.time.Instant;
import java.util.UUID;
import lombok.Data;

/**
 * Dano registado pelo instalador num carro da campanha, com a foto: só a empresa de publicidade o vê.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 15/12/2026
 */
@Data
public class DamageRowDto {

	private UUID id;

	private String plate;

	private String note;

	private UUID photoFileId;

	private Instant at;

	private String recordedBy;

}
