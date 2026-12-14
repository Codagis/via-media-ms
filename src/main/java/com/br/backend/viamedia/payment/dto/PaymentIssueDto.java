package com.br.backend.viamedia.payment.dto;

import com.br.backend.viamedia.payment.enums.IssueKind;
import com.br.backend.viamedia.payment.enums.IssueReason;
import com.br.backend.viamedia.payment.enums.IssueSide;
import com.br.backend.viamedia.payment.enums.IssueStatus;
import lombok.Data;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Uma linha de Problemas (T-01.03): o pagamento (tipo, id, campanha, descrição e valor), as duas partes, o lado de quem
 * está a ver, o estado da conversa e do pagamento, o motivo e quem abriu, escalou e resolveu. Preenchido pelo
 * {@code BeanPropertyRowMapper} a partir dos aliases da consulta.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 11/12/2026
 */
@Data
public class PaymentIssueDto {

	private UUID issueId;

	private IssueKind kind;

	private UUID id;

	private UUID campaignId;

	private String campaignTitle;

	private String title;

	private BigDecimal amount;

	private String receiverName;

	private String payerName;

	private IssueSide me;

	private boolean platformIsParty;

	private IssueStatus status;

	private String targetStatus;

	private IssueReason reason;

	private String note;

	private IssueSide openedBy;

	private String openedByName;

	private Instant openedAt;

	private Instant escalatedAt;

	private String escalatedByName;

	private Instant resolvedAt;

	private String resolvedByName;

	private String resolutionNote;

	private Instant lastAt;

}
