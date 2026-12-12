package com.br.backend.viamedia.payment.dto;

import com.br.backend.viamedia.payment.enums.IssueKind;
import com.br.backend.viamedia.payment.enums.IssueSide;
import lombok.Data;

import java.util.UUID;

/**
 * Pagamento sobre o qual se pode abrir um problema, visto por uma pessoa: a campanha, o estado, se já foi pago (ou
 * declarado pago), o lado da pessoa (vazio se não é parte) e se a Via Media é uma das partes. Preenchido pelo
 * {@code BeanPropertyRowMapper} a partir dos aliases da consulta.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 11/12/2026
 */
@Data
public class PaymentTargetDto {

	private IssueKind kind;

	private UUID targetId;

	private UUID campaignId;

	private String targetStatus;

	private boolean paid;

	private IssueSide me;

	private boolean platformIsParty;

}
