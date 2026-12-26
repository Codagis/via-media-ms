package com.br.backend.viamedia.payment.service;

import com.br.backend.viamedia.campaign.enums.PaymentPlanKind;
import com.br.backend.viamedia.campaign.service.PricingService;
import com.br.backend.viamedia.commons.vo.DateRange;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.IntStream;

/**
 * Calendário das prestações de uma campanha (PA-05, US-15.01): o plano único tem uma prestação na data indicada; o
 * mensal tem uma por mês do período, no dia fixo (ou no último dia, se o mês for mais curto). As prestações dos
 * participantes, as da agência à Via Media e as faturas do plano caem nas mesmas datas.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 24/12/2026
 */
@Service
@RequiredArgsConstructor
public class InstallmentScheduleService {

	private final PricingService pricing;

	public List<LocalDate> dates(PaymentPlanKind kind, LocalDate paymentDate, Integer paymentDay, LocalDate startsOn, LocalDate endsOn) {
		if (kind == PaymentPlanKind.SINGLE) {
			return List.of(paymentDate);
		}
		return IntStream.rangeClosed(1, months(startsOn, endsOn))
				.mapToObj(offset -> {
					LocalDate month = startsOn.withDayOfMonth(1).plusMonths(offset);
					return month.withDayOfMonth(Math.min(paymentDay, month.lengthOfMonth()));
				})
				.toList();
	}

	public int months(LocalDate startsOn, LocalDate endsOn) {
		return pricing.months(new DateRange(startsOn, endsOn));
	}

}
