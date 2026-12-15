package com.br.backend.viamedia.campaign.service;

import com.br.backend.viamedia.campaign.dto.CategoryPriceDto;
import com.br.backend.viamedia.campaign.dto.PriceFactorDto;
import com.br.backend.viamedia.campaign.dto.PricingQuoteDto;
import com.br.backend.viamedia.campaign.dto.PricingQuoteRequest;
import com.br.backend.viamedia.campaign.enums.VinylSize;
import com.br.backend.viamedia.campaign.vo.PricingInput;
import com.br.backend.viamedia.commons.exception.DomainRuleViolationException;
import com.br.backend.viamedia.commons.exception.InvalidFieldsException;
import com.br.backend.viamedia.commons.vo.DateRange;
import com.br.backend.viamedia.organization.entity.Organization;
import com.br.backend.viamedia.organization.repository.OrganizationRepository;
import com.br.backend.viamedia.plan.dto.DurationDiscountDto;
import com.br.backend.viamedia.plan.dto.PricingRulesDto;
import com.br.backend.viamedia.plan.entity.ServicePlan;
import com.br.backend.viamedia.plan.repository.PricingRuleSetRepository;
import com.br.backend.viamedia.plan.repository.ServicePlanRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Sugestão de preço das campanhas (T-02.02): base da categoria × fator da cidade × fator dos locais × fator
 * do tamanho × meses × (1 − desconto), com as regras em vigor (T-08.11). Com várias categorias vale a mais
 * cara e com várias zonas a cidade com o maior fator. A gestão da Via Media é o preço do plano por carro e
 * por mês; sem plano, a percentagem das regras. Os valores por carro são arredondados a múltiplos de 5 €.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 15/12/2026
 */
@Service
@RequiredArgsConstructor
public class PricingService {

	private static final BigDecimal FIVE = BigDecimal.valueOf(5);

	private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

	private static final double DAYS_PER_MONTH = 30.0;

	private static final int MONEY_SCALE = 2;

	private static final int DIVISION_SCALE = 10;

	private static final Map<VinylSize, String> SIZE_CODES = Map.of(VinylSize.SMALL, "S", VinylSize.MEDIUM, "M", VinylSize.LARGE, "L");

	private final PricingRuleSetRepository rules;

	private final OrganizationRepository organizations;

	private final ServicePlanRepository plans;

	private final JsonMapper json;

	@Transactional(readOnly = true)
	public PricingQuoteDto quote(UUID organizationId, PricingQuoteRequest request) {
		if (!request.endsOn().isAfter(request.startsOn())) {
			throw new InvalidFieldsException(Map.of("endsOn", "O fim tem de ser depois do início."));
		}
		List<String> districts = Optional.ofNullable(request.districts()).orElse(List.of());
		PricingInput input = new PricingInput(request.monthlyAmount(), request.categories(), districts, DateRange.of(request.startsOn(), request.endsOn()),
				request.applicationTypes(), request.vinylSize(), request.vehiclesRequired());
		return calculate(input, planFee(organizationId));
	}

	public Optional<BigDecimal> planFee(UUID organizationId) {
		return organizations.findById(organizationId)
				.map(Organization::getPlanId)
				.flatMap(plans::findById)
				.map(ServicePlan::getPricePerVehicle)
				.map(price -> price.amount());
	}

	public int months(DateRange period) {
		return (int) Math.max(1, Math.round(period.days() / DAYS_PER_MONTH));
	}

	public PricingQuoteDto calculate(PricingInput input, Optional<BigDecimal> planFee) {
		PricingRulesDto rules = activeRules();
		int months = months(input.period());
		BigDecimal cityFactor = input.districts().stream()
				.map(district -> rules.cityFactor().getOrDefault(district, BigDecimal.ONE))
				.max(Comparator.naturalOrder())
				.orElse(BigDecimal.ONE);
		BigDecimal discount = rules.durationDiscount().stream()
				.filter(step -> months >= step.minMonths())
				.map(DurationDiscountDto::pct)
				.max(Comparator.naturalOrder())
				.orElse(BigDecimal.ZERO);
		BigDecimal applicationFactor = money(input.applicationTypes().stream()
				.map(type -> rules.applicationFactor().getOrDefault(type.name(), BigDecimal.ZERO))
				.reduce(BigDecimal.ZERO, BigDecimal::add));
		BigDecimal sizeFactor = rules.sizeFactor().getOrDefault(SIZE_CODES.get(input.vinylSize()), BigDecimal.ONE);
		BigDecimal multiplier = cityFactor.multiply(applicationFactor).multiply(sizeFactor).multiply(BigDecimal.valueOf(months))
				.multiply(BigDecimal.ONE.subtract(discount.divide(HUNDRED, DIVISION_SCALE, RoundingMode.HALF_UP)));
		List<CategoryPriceDto> breakdown = input.categories().stream()
				.sorted()
				.map(category -> new CategoryPriceDto(category,
						roundToFive(rules.basePerMonth().getOrDefault(category.name(), BigDecimal.ZERO).multiply(multiplier))))
				.toList();
		BigDecimal suggested = breakdown.stream().map(CategoryPriceDto::perVehicle).max(Comparator.naturalOrder()).orElse(BigDecimal.ZERO);
		BigDecimal suggestedMonthly = roundToFive(suggested.divide(BigDecimal.valueOf(months), DIVISION_SCALE, RoundingMode.HALF_UP));
		BigDecimal monthlyAmount = Optional.ofNullable(input.monthlyAmount()).filter(amount -> amount.signum() > 0).map(PricingService::money)
				.orElse(suggestedMonthly);
		BigDecimal amountPerVehicle = money(monthlyAmount.multiply(BigDecimal.valueOf(months)));
		BigDecimal participantsTotal = money(amountPerVehicle.multiply(BigDecimal.valueOf(input.vehicles())));
		BigDecimal platformFee = planFee.map(fee -> money(fee.multiply(BigDecimal.valueOf((long) input.vehicles() * months))))
				.orElseGet(() -> money(participantsTotal.multiply(rules.platformFeePct()).divide(HUNDRED, DIVISION_SCALE, RoundingMode.HALF_UP)));
		List<PriceFactorDto> factors = List.of(
				new PriceFactorDto("Duração", input.period().days() + " dias (" + months + " " + monthsLabel(months) + ")"),
				new PriceFactorDto("Fator cidade", factor(cityFactor)),
				new PriceFactorDto(applicationLabel(input.applicationTypes().size()), factor(applicationFactor)),
				new PriceFactorDto("Tamanho do vinil", factor(sizeFactor)),
				new PriceFactorDto("Desconto de duração", discountLabel(discount)));
		return new PricingQuoteDto(suggestedMonthly, monthlyAmount, amountPerVehicle, months, breakdown, factors, participantsTotal, platformFee,
				money(participantsTotal.add(platformFee)));
	}

	private PricingRulesDto activeRules() {
		return rules.findActiveRules()
				.map(text -> json.readValue(text, PricingRulesDto.class))
				.filter(found -> Objects.nonNull(found.basePerMonth()))
				.orElseThrow(() -> new DomainRuleViolationException("As regras de preço ainda não estão configuradas."));
	}

	private static BigDecimal roundToFive(BigDecimal value) {
		return value.divide(FIVE, 0, RoundingMode.HALF_UP).multiply(FIVE).setScale(MONEY_SCALE, RoundingMode.HALF_UP);
	}

	private static BigDecimal money(BigDecimal value) {
		return value.setScale(MONEY_SCALE, RoundingMode.HALF_UP);
	}

	private static String factor(BigDecimal value) {
		return "×" + value.setScale(MONEY_SCALE, RoundingMode.HALF_UP).toPlainString();
	}

	private static String monthsLabel(int months) {
		if (months == 1) {
			return "mês";
		}
		return "meses";
	}

	private static String applicationLabel(int places) {
		if (places > 1) {
			return String.format(Locale.ROOT, "Locais da aplicação (%d)", places);
		}
		return "Local da aplicação";
	}

	private static String discountLabel(BigDecimal discount) {
		if (discount.signum() == 0) {
			return "—";
		}
		return "−" + discount.stripTrailingZeros().toPlainString() + "%";
	}

}
