package com.br.backend.viamedia.campaign.vo;

import com.br.backend.viamedia.campaign.enums.PaymentPlanKind;
import com.br.backend.viamedia.campaign.enums.PaymentResponsibility;
import com.br.backend.viamedia.commons.validation.DomainGuard;
import com.br.backend.viamedia.commons.vo.Money;
import jakarta.persistence.AttributeOverride;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.Embedded;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;

import java.time.LocalDate;

/**
 * Condições de pagamento aos participantes de uma campanha: valor mensal e total por veículo, plano de
 * pagamento (único numa data ou mensal num dia do mês) e quem paga (Via Media ou a própria empresa de
 * publicidade).
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Embeddable
public record ParticipantPayment(
		@Embedded
		@AttributeOverride(name = "amount", column = @Column(name = "monthly_amount", precision = 10, scale = 2))
		Money monthlyAmount,
		@Embedded
		@AttributeOverride(name = "amount", column = @Column(name = "amount_per_vehicle", precision = 12, scale = 2))
		Money amountPerVehicle,
		@Enumerated(EnumType.STRING) @Column(name = "payment_plan_kind", length = 10) PaymentPlanKind planKind,
		@Column(name = "payment_date") LocalDate paymentDate,
		@Column(name = "payment_day") Short paymentDay,
		@Enumerated(EnumType.STRING) @Column(name = "payment_by", length = 10) PaymentResponsibility paidBy) {

	private static final int LAST_DAY_OF_MONTH = 31;

	public ParticipantPayment {
		DomainGuard.notNull(monthlyAmount, "O valor mensal");
		DomainGuard.notNull(amountPerVehicle, "O valor por veículo");
		DomainGuard.notNull(planKind, "O plano de pagamento");
		DomainGuard.notNull(paidBy, "Quem paga");
		DomainGuard.require(planKind != PaymentPlanKind.SINGLE || paymentDate != null, "O pagamento único precisa de uma data.");
		DomainGuard.require(planKind != PaymentPlanKind.MONTHLY || isValidDay(paymentDay), "O pagamento mensal precisa de um dia entre 1 e 31.");
	}

	public static ParticipantPayment single(Money monthlyAmount, Money amountPerVehicle, LocalDate paymentDate, PaymentResponsibility paidBy) {
		return new ParticipantPayment(monthlyAmount, amountPerVehicle, PaymentPlanKind.SINGLE, paymentDate, null, paidBy);
	}

	public static ParticipantPayment monthly(Money monthlyAmount, Money amountPerVehicle, short paymentDay, PaymentResponsibility paidBy) {
		return new ParticipantPayment(monthlyAmount, amountPerVehicle, PaymentPlanKind.MONTHLY, null, paymentDay, paidBy);
	}

	private static boolean isValidDay(Short day) {
		return day != null && day >= 1 && day <= LAST_DAY_OF_MONTH;
	}

}
