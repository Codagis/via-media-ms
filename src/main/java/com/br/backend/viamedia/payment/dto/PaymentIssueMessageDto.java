package com.br.backend.viamedia.payment.dto;

import com.br.backend.viamedia.payment.enums.IssueEvent;
import com.br.backend.viamedia.payment.enums.IssueSide;
import lombok.Data;

import java.time.Instant;
import java.util.UUID;

/**
 * Mensagem da conversa de um problema de pagamento: quando, quem escreveu e de que lado, o texto, o ficheiro anexado
 * (só o id; o link de download pede-se a {@code /api/v1/files}) e o evento automático, quando o há. Preenchido pelo
 * {@code BeanPropertyRowMapper} a partir dos aliases da consulta.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 11/12/2026
 */
@Data
public class PaymentIssueMessageDto {

	private UUID id;

	private Instant at;

	private String byName;

	private IssueSide side;

	private String text;

	private UUID fileId;

	private IssueEvent event;

}
