package com.br.backend.viamedia.payment.service;

import com.br.backend.viamedia.commons.exception.ResourceNotFoundException;
import com.br.backend.viamedia.commons.vo.Iban;
import com.br.backend.viamedia.commons.vo.Money;
import com.br.backend.viamedia.identity.enums.NotificationTopic;
import com.br.backend.viamedia.notification.service.NotificationService;
import com.br.backend.viamedia.payment.dto.AgencyPaymentsDto;
import com.br.backend.viamedia.payment.dto.BrandPaymentRequest;
import com.br.backend.viamedia.payment.dto.ReceivableDto;
import com.br.backend.viamedia.payment.entity.Receivable;
import com.br.backend.viamedia.payment.enums.ReceivableLeg;
import com.br.backend.viamedia.payment.repository.ReceivableRepository;
import com.br.backend.viamedia.plan.service.PlanChargeService;
import com.br.backend.viamedia.security.authentication.AuthenticatedUser;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;

/**
 * Pagamentos a receber da marca (T-02.09, US-16.01, PA-08). O dinheiro não passa pela plataforma: a agência regista o
 * valor e a data combinados com a marca e marca como recebido; a marca é avisada; o valor passa a em atraso no dia
 * seguinte à data se ninguém o pagou. A agência vem sempre da sessão e o que não é dela responde 404.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 24/12/2026
 */
@Service
@RequiredArgsConstructor
public class AgencyReceivableService {

	private static final ZoneId LISBON = ZoneId.of("Europe/Lisbon");

	private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");

	private static final String NOT_FOUND = "Pagamento não encontrado.";

	private final ReceivableRepository receivables;

	private final NotificationService notifications;

	private final AgencyDirectPaymentService directPayments;

	private final PlanChargeService planCharges;

	@Transactional
	public void openBrandPayment(UUID campaignId, UUID agencyOrgId, UUID advertiserOrgId, Iban agencyIban, LocalDate dueOn) {
		receivables.save(new Receivable(campaignId, ReceivableLeg.BRAND_TO_AGENCY, null, advertiserOrgId, agencyOrgId, agencyIban, Money.ZERO, dueOn));
	}

	@Transactional(readOnly = true)
	public AgencyPaymentsDto payments(AuthenticatedUser principal) {
		UUID agencyId = principal.organizationId();
		return new AgencyPaymentsDto(
				receivables.findForAgency(agencyId, ReceivableLeg.BRAND_TO_AGENCY),
				receivables.findForAgency(agencyId, ReceivableLeg.AGENCY_TO_PLATFORM),
				directPayments.direct(agencyId),
				planCharges.forAgency(agencyId),
				receivables.findPaymentCampaigns(agencyId));
	}

	@Transactional
	public ReceivableDto agree(AuthenticatedUser principal, UUID receivableId, BrandPaymentRequest request) {
		ReceivableDto current = visible(principal, receivableId);
		Receivable receivable = receivables.findById(receivableId).orElseThrow(() -> new ResourceNotFoundException(NOT_FOUND));
		receivable.agree(Money.euros(request.amount()), request.dueOn(), today());
		receivables.saveAndFlush(receivable);
		notifyBrand(receivableId, "Pagamento da campanha",
				current.getCampaignTitle() + ": " + euros(receivable.getAmount()) + " até " + DATE.format(receivable.getDueOn()) + ".",
				current.getCampaignId());
		return visible(principal, receivableId);
	}

	@Transactional
	public ReceivableDto markReceived(AuthenticatedUser principal, UUID receivableId) {
		ReceivableDto current = visible(principal, receivableId);
		Receivable receivable = receivables.findById(receivableId).orElseThrow(() -> new ResourceNotFoundException(NOT_FOUND));
		if (receivable.isPaid()) {
			return current;
		}
		receivable.confirmReceived();
		receivables.saveAndFlush(receivable);
		notifyBrand(receivableId, "Pagamento confirmado",
				current.getCampaignTitle() + ": " + current.getToName() + " confirmou que recebeu " + euros(receivable.getAmount()) + ".",
				current.getCampaignId());
		return visible(principal, receivableId);
	}

	@Transactional
	public int markOverdue() {
		LocalDate today = today();
		List<Receivable> due = receivables.findAllById(receivables.findDueToOverdue(today));
		due.forEach(receivable -> receivable.markOverdue(today));
		receivables.saveAll(due);
		return due.size();
	}

	private ReceivableDto visible(AuthenticatedUser principal, UUID receivableId) {
		return receivables.findForAgency(principal.organizationId(), ReceivableLeg.BRAND_TO_AGENCY, receivableId)
				.orElseThrow(() -> new ResourceNotFoundException(NOT_FOUND));
	}

	private void notifyBrand(UUID receivableId, String title, String body, UUID campaignId) {
		String link = "/brand/payments/pay/" + campaignId;
		receivables.findBrandUserIds(receivableId)
				.forEach(userId -> notifications.notify(userId, NotificationTopic.PAYMENTS, title, body, link));
	}

	private static String euros(Money money) {
		return money.amount().setScale(2, RoundingMode.HALF_UP).toPlainString().replace('.', ',') + " €";
	}

	private static LocalDate today() {
		return LocalDate.now(LISBON);
	}

}
