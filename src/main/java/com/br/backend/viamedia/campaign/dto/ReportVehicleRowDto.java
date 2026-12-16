package com.br.backend.viamedia.campaign.dto;

import com.br.backend.viamedia.campaign.enums.CampaignVehicleStatus;
import com.br.backend.viamedia.commons.enums.VehicleCategory;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import lombok.Data;

/**
 * Carro instalado na campanha, lido para o relatório final.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 15/12/2026
 */
@Data
public class ReportVehicleRowDto {

	private UUID campaignVehicleId;

	private String plate;

	private VehicleCategory category;

	private String zone;

	private CampaignVehicleStatus status;

	private Instant installedAt;

	private Instant removedAt;

	private BigDecimal km;

}
