package com.br.backend.viamedia.locality.dto;

import lombok.Data;

/**
 * Linha da consulta dos concelhos: o distrito e o concelho, já na ordem das listas.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 09/12/2026
 */
@Data
public class MunicipalityRowDto {

	private String district;

	private String municipality;

}
