package com.br.backend.viamedia.moderation.dto;

import lombok.Data;

import java.time.Instant;

/**
 * Uma entrada do histórico da conta bloqueada: quando e o quê (título e texto da notificação). Preenchido pelo
 * {@code BeanPropertyRowMapper} a partir dos aliases da consulta.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 10/12/2026
 */
@Data
public class HistoryEntryDto {

	private Instant at;

	private String text;

}
