package com.br.backend.viamedia.plan.dto;

import com.br.backend.viamedia.plan.enums.PlanFeature;
import lombok.Data;

import java.util.UUID;

/**
 * Função incluída num plano, na consulta dos planos que se podem escolher.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 08/12/2026
 */
@Data
public class PlanFeatureDto {

	private UUID planId;

	private PlanFeature feature;

}
