package com.br.backend.viamedia.campaign.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import lombok.Data;

/**
 * Quilómetros e número de fotos de instalação de cada matrícula instalada na campanha.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 15/12/2026
 */
@Data
public class KmByPlateRowDto {

	private UUID campaignVehicleId;

	private String plate;

	private BigDecimal km;

	private Instant installedAt;

	private int photos;

}
