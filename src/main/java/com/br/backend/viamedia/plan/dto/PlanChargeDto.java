package com.br.backend.viamedia.plan.dto;

import com.br.backend.viamedia.plan.enums.PlanChargeStatus;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Data;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Fatura do plano da Via Media à agência numa prestação de uma campanha (T-02.10, US-16.03, PA-06): o preço congelado
 * na campanha × os carros ativos × os meses, a data, o estado (em atraso se passou a data) e o comprovativo da baixa.
 * Preenchido pelo {@code BeanPropertyRowMapper} a partir dos aliases da consulta.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 24/12/2026
 */
@Data
public class PlanChargeDto {

	private UUID id;

	private UUID campaignId;

	private String campaignTitle;

	private String planName;

	private int installment;

	private int vehicles;

	private int months;

	private BigDecimal pricePerVehicle;

	private BigDecimal amount;

	private LocalDate dueOn;

	private PlanChargeStatus status;

	private boolean overdue;

	private Instant paidAt;

	private UUID proofFileId;

	private String proofName;

	@JsonIgnore
	private UUID agencyOrgId;

	@JsonIgnore
	private Instant reminderSentAt;

	@JsonIgnore
	private Instant dueNoticeSentAt;

	@JsonIgnore
	private Instant overdueNoticeSentAt;

}
