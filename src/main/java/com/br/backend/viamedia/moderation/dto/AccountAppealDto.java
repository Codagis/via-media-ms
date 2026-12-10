package com.br.backend.viamedia.moderation.dto;

import com.br.backend.viamedia.moderation.enums.AppealStatus;

import java.time.Instant;

/**
 * O recurso da pessoa a um alerta ou bloqueio: o texto, quando foi enviado, o estado e a resposta da Via Media.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 10/12/2026
 */
public record AccountAppealDto(String text, Instant at, AppealStatus status, String answer, Instant decidedAt, String decidedBy) {
}
