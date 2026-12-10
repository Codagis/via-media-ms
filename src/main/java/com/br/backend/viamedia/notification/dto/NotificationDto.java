package com.br.backend.viamedia.notification.dto;

import lombok.Data;

import java.time.Instant;
import java.util.UUID;

/**
 * Notificação na caixa da pessoa: quando chegou, o título, o texto, o link para o ecrã relacionado e se já foi lida.
 * Preenchido pelo {@code BeanPropertyRowMapper} a partir dos aliases da consulta.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 10/12/2026
 */
@Data
public class NotificationDto {

	private UUID id;

	private Instant at;

	private String title;

	private String body;

	private String link;

	private boolean read;

}
