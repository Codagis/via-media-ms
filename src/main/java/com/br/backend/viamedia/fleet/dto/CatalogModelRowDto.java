package com.br.backend.viamedia.fleet.dto;

import lombok.Data;

/**
 * Linha da consulta do catálogo: a marca, o modelo e as categorias da Uber que ele faz, separadas por vírgulas.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 10/12/2026
 */
@Data
public class CatalogModelRowDto {

	private String brand;

	private String model;

	private String categories;

}
