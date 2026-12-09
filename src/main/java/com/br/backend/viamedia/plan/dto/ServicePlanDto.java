package com.br.backend.viamedia.plan.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Plano de serviço na consulta dos planos que se podem escolher: nome, descrição e preço por veículo e por mês.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 08/12/2026
 */
@Data
public class ServicePlanDto {

	private UUID id;

	private String name;

	private String description;

	private BigDecimal pricePerVehicle;

}
