package com.br.backend.viamedia.campaign.dto;

import com.br.backend.viamedia.commons.enums.VehicleCategory;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import lombok.Data;

/**
 * Última posição conhecida, com uma hora de atraso, de um carro ativo da campanha, sem identificar o motorista.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 15/12/2026
 */
@Data
public class VehiclePositionRowDto {

	private UUID campaignVehicleId;

	private String plate;

	private VehicleCategory category;

	private BigDecimal kmTotal;

	private double lat;

	private double lng;

	private Instant at;

}
