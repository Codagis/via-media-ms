package com.br.backend.viamedia.campaign.dto;

import java.util.UUID;
import lombok.Data;

/**
 * Pessoa de uma conta participante a avisar de uma mudança na campanha, com a área da aplicação onde a vê.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 15/12/2026
 */
@Data
public class ParticipantRecipientRowDto {

	private UUID userId;

	private String area;

}
