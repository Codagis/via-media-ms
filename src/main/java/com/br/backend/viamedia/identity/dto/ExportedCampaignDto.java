package com.br.backend.viamedia.identity.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

/**
 * Uma participação numa campanha na exportação RGPD: a campanha, o carro, as datas e os km.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 10/12/2026
 */
@Data
public class ExportedCampaignDto {

	private String campaignTitle;

	private String advertiserName;

	private String plate;

	private String status;

	private LocalDate bookedFrom;

	private LocalDate bookedTo;

	private Instant installedAt;

	private Instant removedAt;

	private BigDecimal kmTotal;

}
