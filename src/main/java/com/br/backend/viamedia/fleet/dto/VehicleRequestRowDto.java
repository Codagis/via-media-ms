package com.br.backend.viamedia.fleet.dto;

import com.br.backend.viamedia.fleet.enums.VehicleRequestStatus;
import lombok.Data;

import java.time.Instant;
import java.util.UUID;

/**
 * Linha da consulta dos pedidos de inclusão de modelo: o pedido, a conta e a pessoa que o fez, e as categorias da Uber
 * com que o modelo foi incluído, separadas por vírgulas.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 10/12/2026
 */
@Data
public class VehicleRequestRowDto {

	private UUID id;

	private UUID organizationId;

	private String organizationName;

	private String requestedByName;

	private String brand;

	private String model;

	private String note;

	private VehicleRequestStatus status;

	private String categories;

	private String resolution;

	private Instant createdAt;

	private Instant resolvedAt;

}
