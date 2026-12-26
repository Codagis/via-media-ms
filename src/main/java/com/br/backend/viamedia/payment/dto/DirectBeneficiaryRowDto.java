package com.br.backend.viamedia.payment.dto;

import com.br.backend.viamedia.campaign.enums.PaymentPlanKind;
import com.br.backend.viamedia.organization.enums.OrganizationType;
import com.br.backend.viamedia.organization.enums.VatRegime;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Quem recebe diretamente da agência numa campanha paga por ela (T-02.10, pacote "só plataforma"): o plano de pagamento
 * da campanha e o titular (frota ou independente) com o IBAN, o regime de IVA e os carros instalados. Preenchido pelo
 * {@code BeanPropertyRowMapper}.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 24/12/2026
 */
@Data
public class DirectBeneficiaryRowDto {

	private UUID campaignId;

	private String title;

	private PaymentPlanKind paymentPlanKind;

	private LocalDate paymentDate;

	private Integer paymentDay;

	private LocalDate startsOn;

	private LocalDate endsOn;

	private BigDecimal monthlyAmount;

	private BigDecimal amountPerVehicle;

	private UUID organizationId;

	private String name;

	private OrganizationType type;

	private String iban;

	private VatRegime vatRegime;

	private int vehicles;

}
