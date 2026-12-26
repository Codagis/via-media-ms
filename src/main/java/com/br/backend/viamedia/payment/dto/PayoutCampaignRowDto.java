package com.br.backend.viamedia.payment.dto;

import com.br.backend.viamedia.campaign.enums.CampaignStatus;
import com.br.backend.viamedia.campaign.enums.PaymentPlanKind;
import com.br.backend.viamedia.campaign.enums.PaymentResponsibility;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Campanha em que a frota ou o independente recebe (T-04.04): estado, quem paga e o plano de pagamento aos participantes. Preenchido pelo {@code BeanPropertyRowMapper}.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 24/12/2026
 */
@Data
public class PayoutCampaignRowDto {

	private UUID campaignId;

	private String title;

	private CampaignStatus status;

	private PaymentResponsibility paymentBy;

	private UUID agencyOrgId;

	private String agencyName;

	private PaymentPlanKind paymentPlanKind;

	private LocalDate paymentDate;

	private Integer paymentDay;

	private LocalDate startsOn;

	private LocalDate endsOn;

	private BigDecimal monthlyAmount;

	private BigDecimal amountPerVehicle;

}
