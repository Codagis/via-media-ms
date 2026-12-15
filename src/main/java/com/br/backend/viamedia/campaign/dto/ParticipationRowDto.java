package com.br.backend.viamedia.campaign.dto;

import lombok.Data;

/**
 * Funil da campanha: contas avisadas, que fizeram oferta, que aceitaram os termos e com carros atribuídos. As avisadas ficam a nulo enquanto a divulgação (PA-02) não registar quem foi avisado.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 15/12/2026
 */
@Data
public class ParticipationRowDto {

	private Integer notified;

	private int offered;

	private int accepted;

	private int assigned;

}
