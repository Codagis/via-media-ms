package com.br.backend.viamedia.campaign.dto;

import lombok.Data;

import java.time.Instant;

/**
 * Linha da consulta do contrato mais recente de uma campanha.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 15/12/2026
 */
@Data
public class ContractRowDto {

	private int contractVersion;

	private String terms;

	private String sha256;

	private Instant createdAt;

}
