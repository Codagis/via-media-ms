package com.br.backend.viamedia.plan.service;

import com.br.backend.viamedia.commons.exception.ResourceNotFoundException;
import com.br.backend.viamedia.commons.vo.FileReference;
import com.br.backend.viamedia.commons.vo.Money;
import com.br.backend.viamedia.plan.dto.PlanChargeDto;
import com.br.backend.viamedia.plan.entity.PlanCharge;
import com.br.backend.viamedia.plan.repository.PlanChargeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.stream.IntStream;

/**
 * Faturas do plano às agências (PA-06, US-16.03): nascem quando a campanha fica ativa, uma por prestação, nas mesmas
 * datas das prestações dos participantes, com o preço congelado na campanha × os carros ativos × os meses. A agência dá
 * baixa com o comprovativo da transferência. O que não é da agência responde 404.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 24/12/2026
 */
@Service
@RequiredArgsConstructor
public class PlanChargeService {

	private static final String NOT_FOUND = "Fatura não encontrada.";

	private final PlanChargeRepository charges;

	@Transactional(readOnly = true)
	public boolean hasCharges(UUID campaignId) {
		return charges.existsForCampaign(campaignId);
	}

	@Transactional
	public void open(UUID agencyOrgId, UUID campaignId, String planName, Money pricePerVehicle, List<LocalDate> dates, int vehicles, int monthsPerCharge) {
		List<PlanCharge> created = IntStream.rangeClosed(1, dates.size())
				.mapToObj(number -> new PlanCharge(agencyOrgId, campaignId, planName, pricePerVehicle, (short) number, vehicles, (short) monthsPerCharge,
						dates.get(number - 1)))
				.toList();
		charges.saveAll(created);
	}

	@Transactional(readOnly = true)
	public List<PlanChargeDto> forAgency(UUID agencyOrgId) {
		return charges.findForAgency(agencyOrgId);
	}

	@Transactional(readOnly = true)
	public Optional<PlanChargeDto> find(UUID agencyOrgId, UUID chargeId) {
		return charges.findForAgency(agencyOrgId, chargeId);
	}

	@Transactional
	public PlanChargeDto markPaid(UUID agencyOrgId, UUID chargeId, FileReference proof) {
		charges.findForAgency(agencyOrgId, chargeId).orElseThrow(() -> new ResourceNotFoundException(NOT_FOUND));
		PlanCharge charge = charges.findById(chargeId).orElseThrow(() -> new ResourceNotFoundException(NOT_FOUND));
		if (!charge.isPaid()) {
			charge.markPaid(proof);
			charges.saveAndFlush(charge);
		}
		return charges.findForAgency(agencyOrgId, chargeId).orElseThrow(() -> new ResourceNotFoundException(NOT_FOUND));
	}

	@Transactional(readOnly = true)
	public List<PlanChargeDto> openDueBy(LocalDate limit) {
		return charges.findOpenDueBy(limit);
	}

	@Transactional
	public void markReminderSent(UUID chargeId) {
		update(chargeId, PlanCharge::markReminderSent);
	}

	@Transactional
	public void markDueNoticeSent(UUID chargeId) {
		update(chargeId, PlanCharge::markDueNoticeSent);
	}

	@Transactional
	public void markOverdueNoticeSent(UUID chargeId) {
		update(chargeId, PlanCharge::markOverdueNoticeSent);
	}

	private void update(UUID chargeId, Consumer<PlanCharge> change) {
		PlanCharge charge = charges.findById(chargeId).orElseThrow(() -> new ResourceNotFoundException(NOT_FOUND));
		change.accept(charge);
		charges.save(charge);
	}

}
