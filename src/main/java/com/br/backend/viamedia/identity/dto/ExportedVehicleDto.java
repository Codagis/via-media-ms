package com.br.backend.viamedia.identity.dto;

import lombok.Data;

import java.time.Instant;

/**
 * Um veículo na exportação RGPD: o que a pessoa conduz ou, no motorista independente, os da própria conta.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 10/12/2026
 */
@Data
public class ExportedVehicleDto {

	private String plate;

	private String brand;

	private String model;

	private Short manufactureYear;

	private String district;

	private String municipality;

	private String status;

	private Instant createdAt;

}
