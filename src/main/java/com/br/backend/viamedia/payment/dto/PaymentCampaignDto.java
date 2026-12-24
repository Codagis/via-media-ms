package com.br.backend.viamedia.payment.dto;

import com.br.backend.viamedia.campaign.enums.PaymentResponsibility;
import lombok.Data;

import java.util.UUID;

/**
 * Uma campanha da agência nos pagamentos (T-02.09): quem paga os participantes e se já recebeu tudo da marca.
 * Preenchido pelo {@code BeanPropertyRowMapper} a partir dos aliases da consulta.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 24/12/2026
 */
@Data
public class PaymentCampaignDto {

	private UUID campaignId;

	private String title;

	private boolean receiveDone;

	private boolean payDone;

	private PaymentResponsibility paymentBy;

	private String payerName;

	private String agencyName;

}
