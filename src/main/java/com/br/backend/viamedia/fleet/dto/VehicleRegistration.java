package com.br.backend.viamedia.fleet.dto;

import com.br.backend.viamedia.commons.vo.LicensePlate;
import com.br.backend.viamedia.commons.vo.Locality;
import com.br.backend.viamedia.fleet.vo.VehicleSpecification;

import java.util.Optional;

/**
 * Dados de um veículo já validados para o registo: a matrícula, a especificação (marca e modelo como no catálogo,
 * quando lá estão), a localidade de origem, a zona habitual e o catálogo encontrado (vazio se o modelo não está na
 * lista e foi pedida a inclusão).
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 10/12/2026
 */
public record VehicleRegistration(LicensePlate plate, VehicleSpecification specification, Locality locality, String habitualZone,
		Optional<CatalogEntry> catalogEntry) {
}
