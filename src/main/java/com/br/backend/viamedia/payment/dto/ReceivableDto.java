package com.br.backend.viamedia.payment.dto;

import com.br.backend.viamedia.payment.enums.ReceivableLeg;
import com.br.backend.viamedia.payment.enums.ReceivableStatus;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Data;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Um pagamento entre empresas numa campanha (T-02.09): quem paga e quem recebe, o valor, a data combinada, o estado e
 * o nome dos comprovativos. Preenchido pelo {@code BeanPropertyRowMapper} a partir dos aliases da consulta.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 24/12/2026
 */
@Data
public class ReceivableDto {

	private UUID id;

	private UUID campaignId;

	private String campaignTitle;

	private ReceivableLeg leg;

	private Integer installment;

	private String fromName;

	private String toName;

	private String toIban;

	private BigDecimal amount;

	private LocalDate dueOn;

	private ReceivableStatus status;

	private Instant paidAt;

	private String proofName;

	private Instant declaredPaidAt;

	private String declaredProofName;

	private Instant exportedAt;

	private Instant reminderSentAt;

	private Instant dueNoticeSentAt;

	@JsonIgnore
	private UUID fromOrgId;

	@JsonIgnore
	private Instant overdueNoticeSentAt;

}
