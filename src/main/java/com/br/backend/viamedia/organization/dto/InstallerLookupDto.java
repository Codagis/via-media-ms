package com.br.backend.viamedia.organization.dto;

import lombok.Data;

import java.util.UUID;

/**
 * Empresa instaladora encontrada pelo NIF (T-02.06): o id, o nome e se já trabalha com a empresa de publicidade que
 * pesquisa. Preenchido pelo {@code BeanPropertyRowMapper} a partir dos aliases da consulta.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 19/12/2026
 */
@Data
public class InstallerLookupDto {

	private UUID id;

	private String name;

	private boolean linked;

}
