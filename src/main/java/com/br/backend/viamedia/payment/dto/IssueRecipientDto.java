package com.br.backend.viamedia.payment.dto;

import com.br.backend.viamedia.payment.enums.IssueSide;
import lombok.Data;

import java.util.UUID;

/**
 * Pessoa a avisar sobre um problema de pagamento: o lado a que pertence e a área da aplicação onde abre a conversa
 * ({@code /admin}, {@code /agency}, {@code /brand}, {@code /fleet} ou {@code /driver}). Preenchido pelo
 * {@code BeanPropertyRowMapper} a partir dos aliases da consulta.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 11/12/2026
 */
@Data
public class IssueRecipientDto {

	private UUID userId;

	private IssueSide side;

	private String area;

}
