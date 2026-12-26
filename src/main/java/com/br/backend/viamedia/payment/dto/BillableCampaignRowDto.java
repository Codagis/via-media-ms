package com.br.backend.viamedia.payment.dto;

import com.br.backend.viamedia.campaign.enums.PaymentPlanKind;
import com.br.backend.viamedia.campaign.enums.PaymentResponsibility;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Campanha já ativa ainda sem as prestações da agência à Via Media ou sem as faturas do plano (PA-05, PA-06): o plano de
 * pagamento aos participantes, o plano congelado na publicação e o que já foi gerado. Preenchido pelo
 * {@code BeanPropertyRowMapper}.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 24/12/2026
 */
@Data
public class BillableCampaignRowDto {

	private UUID campaignId;

	private String title;

	private PaymentResponsibility paymentBy;

	private UUID agencyOrgId;

	private PaymentPlanKind paymentPlanKind;

	private LocalDate paymentDate;

	private Integer paymentDay;

	private LocalDate startsOn;

	private LocalDate endsOn;

	private BigDecimal monthlyAmount;

	private BigDecimal amountPerVehicle;

	private String planName;

	private BigDecimal planFeePerVehicle;

	private boolean platformBilled;

	private boolean planBilled;

}
