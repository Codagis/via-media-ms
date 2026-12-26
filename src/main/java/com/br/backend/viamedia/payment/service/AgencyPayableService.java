package com.br.backend.viamedia.payment.service;

import com.br.backend.viamedia.campaign.enums.PaymentPlanKind;
import com.br.backend.viamedia.campaign.enums.PaymentResponsibility;
import com.br.backend.viamedia.commons.exception.ResourceNotFoundException;
import com.br.backend.viamedia.commons.vo.FileReference;
import com.br.backend.viamedia.commons.vo.Money;
import com.br.backend.viamedia.identity.enums.NotificationTopic;
import com.br.backend.viamedia.notification.service.NotificationService;
import com.br.backend.viamedia.organization.enums.OrganizationType;
import com.br.backend.viamedia.organization.enums.VatRegime;
import com.br.backend.viamedia.payment.dto.BillableCampaignRowDto;
import com.br.backend.viamedia.payment.dto.BillableVehicleRowDto;
import com.br.backend.viamedia.payment.dto.ProofRequest;
import com.br.backend.viamedia.payment.dto.ReceivableDto;
import com.br.backend.viamedia.payment.entity.PayoutRequest;
import com.br.backend.viamedia.payment.entity.Receivable;
import com.br.backend.viamedia.payment.enums.ReceivableLeg;
import com.br.backend.viamedia.payment.enums.ReceivableStatus;
import com.br.backend.viamedia.payment.repository.PayoutRequestRepository;
import com.br.backend.viamedia.payment.repository.ReceivableRepository;
import com.br.backend.viamedia.plan.dto.PlanChargeDto;
import com.br.backend.viamedia.plan.service.PlanChargeService;
import com.br.backend.viamedia.security.authentication.AuthenticatedUser;
import com.br.backend.viamedia.storage.service.FileConfirmationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.stream.IntStream;

/**
 * O que a agência paga à Via Media (T-02.10, US-16.02, US-16.03, PA-05, PA-06). Quando a campanha fica ativa nascem as
 * prestações à Via Media (pacote "com pagamentos": a soma do que os participantes recebem, com IVA) e as faturas do
 * plano (preço congelado × carros ativos × meses), nas mesmas datas das prestações dos participantes. A agência dá baixa
 * com o comprovativo e fica logo pago; a baixa de uma prestação deixa os recibos dos participantes dessa prestação prontos
 * a pagar (T-08.09). Lembretes 2 dias antes, no dia e em atraso. A agência vem sempre da sessão e o que não é dela
 * responde 404.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 24/12/2026
 */
@Service
@RequiredArgsConstructor
public class AgencyPayableService {

	private static final ZoneId LISBON = ZoneId.of("Europe/Lisbon");

	private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");

	private static final BigDecimal VAT_RATE = new BigDecimal("0.23");

	private static final int REMINDER_DAYS = 2;

	private static final String NOT_FOUND = "Pagamento não encontrado.";

	private static final String CHARGE_NOT_FOUND = "Fatura não encontrada.";

	private final ReceivableRepository receivables;

	private final PayoutRequestRepository payouts;

	private final PlanChargeService planCharges;

	private final InstallmentScheduleService schedule;

	private final FileConfirmationService files;

	private final NotificationService notifications;

	private final TransactionTemplate transactions;

	public int generate() {
		List<BillableCampaignRowDto> campaigns = receivables.findCampaignsToBill();
		return (int) campaigns.stream()
				.filter(campaign -> Boolean.TRUE.equals(transactions.execute(status -> bill(campaign))))
				.count();
	}

	public ReceivableDto payPlatform(AuthenticatedUser principal, UUID receivableId, ProofRequest request) {
		ReceivableDto current = platformInstallment(principal.organizationId(), receivableId);
		if (current.getStatus() == ReceivableStatus.PAID) {
			return current;
		}
		FileReference proof = files.readyReference(request.proofFileId(), principal.id());
		transactions.executeWithoutResult(status -> settlePlatform(receivableId, proof));
		return platformInstallment(principal.organizationId(), receivableId);
	}

	public void settlePlatform(UUID receivableId, FileReference proof) {
		Receivable receivable = receivables.findById(receivableId).orElseThrow(() -> new ResourceNotFoundException(NOT_FOUND));
		if (receivable.isPaid()) {
			return;
		}
		receivable.payToPlatform(proof);
		receivables.saveAndFlush(receivable);
		List<PayoutRequest> released = payouts.findAllById(payouts.findViaMediaPayoutIds(receivable.getCampaignId(), receivable.getInstallment()));
		released.forEach(PayoutRequest::markFundsReceived);
		payouts.saveAll(released);
		ReceivableDto paid = platformInstallment(receivable.getFromOrgId(), receivableId);
		String body = paid.getFromName() + " pagou " + euros(paid.getAmount()) + " (" + paid.getCampaignTitle() + ", prestação " + paid.getInstallment()
				+ "). Se o valor não entrou, reporte um problema.";
		financeIds().forEach(userId -> notifications.notify(userId, NotificationTopic.PAYMENTS, "Pagamento recebido", body,
				"/admin/payments/receive/" + paid.getCampaignId()));
	}

	public ReceivableDto platformInstallment(UUID agencyOrgId, UUID receivableId) {
		return receivables.findForAgency(agencyOrgId, ReceivableLeg.AGENCY_TO_PLATFORM, receivableId)
				.orElseThrow(() -> new ResourceNotFoundException(NOT_FOUND));
	}

	public PlanChargeDto payPlanCharge(AuthenticatedUser principal, UUID chargeId, ProofRequest request) {
		UUID agencyOrgId = principal.organizationId();
		PlanChargeDto current = planCharges.find(agencyOrgId, chargeId).orElseThrow(() -> new ResourceNotFoundException(CHARGE_NOT_FOUND));
		if (current.getPaidAt() != null) {
			return current;
		}
		FileReference proof = files.readyReference(request.proofFileId(), principal.id());
		PlanChargeDto paid = planCharges.markPaid(agencyOrgId, chargeId, proof);
		String body = paid.getCampaignTitle() + ": fatura do plano " + paid.getPlanName() + " (prestação " + paid.getInstallment() + ") de "
				+ euros(paid.getAmount()) + " paga. Se o valor não entrou, reporte um problema.";
		financeIds().forEach(userId -> notifications.notify(userId, NotificationTopic.PAYMENTS, "Fatura do plano paga", body,
				"/admin/payments/receive/" + paid.getCampaignId()));
		return paid;
	}

	public int remind() {
		LocalDate today = today();
		LocalDate limit = today.plusDays(REMINDER_DAYS);
		int platform = receivables.findOpenPlatformInstallmentsDueBy(limit).stream()
				.mapToInt(installment -> remindPlatform(installment, today))
				.sum();
		int plan = planCharges.openDueBy(limit).stream()
				.mapToInt(charge -> remindPlan(charge, today))
				.sum();
		return platform + plan;
	}

	private boolean bill(BillableCampaignRowDto campaign) {
		List<BillableVehicleRowDto> vehicles = receivables.findBillableVehicles(campaign.getCampaignId());
		int count = vehicles.stream().mapToInt(BillableVehicleRowDto::getVehicles).sum();
		if (count == 0) {
			return false;
		}
		List<LocalDate> dates = schedule.dates(campaign.getPaymentPlanKind(), campaign.getPaymentDate(), campaign.getPaymentDay(),
				campaign.getStartsOn(), campaign.getEndsOn());
		if (campaign.getPaymentBy() == PaymentResponsibility.VIA_MEDIA && !campaign.isPlatformBilled()) {
			Money perInstallment = vehicles.stream()
					.map(group -> participantGross(perVehicle(campaign), group))
					.reduce(Money.ZERO, Money::plus);
			List<Receivable> installments = IntStream.rangeClosed(1, dates.size())
					.mapToObj(number -> new Receivable(campaign.getCampaignId(), ReceivableLeg.AGENCY_TO_PLATFORM, (short) number,
							campaign.getAgencyOrgId(), null, null, perInstallment, dates.get(number - 1)))
					.toList();
			receivables.saveAll(installments);
		}
		boolean frozenPlan = campaign.getPlanName() != null && campaign.getPlanFeePerVehicle() != null;
		if (frozenPlan && !campaign.isPlanBilled()) {
			int monthsPerCharge = 1;
			if (campaign.getPaymentPlanKind() == PaymentPlanKind.SINGLE) {
				monthsPerCharge = schedule.months(campaign.getStartsOn(), campaign.getEndsOn());
			}
			planCharges.open(campaign.getAgencyOrgId(), campaign.getCampaignId(), campaign.getPlanName(), Money.euros(campaign.getPlanFeePerVehicle()),
					dates, count, monthsPerCharge);
		}
		return true;
	}

	private int remindPlatform(ReceivableDto installment, LocalDate today) {
		String what = installment.getCampaignTitle() + ": prestação " + installment.getInstallment() + " à Via Media de " + euros(installment.getAmount());
		Notice notice = notice(installment.getDueOn(), today, installment.getReminderSentAt(), installment.getDueNoticeSentAt(),
				installment.getOverdueNoticeSentAt(), what, "Pagamento à Via Media");
		if (notice == null) {
			return 0;
		}
		transactions.executeWithoutResult(status -> {
			Receivable receivable = receivables.findById(installment.getId()).orElseThrow(() -> new ResourceNotFoundException(NOT_FOUND));
			notice.installmentMark().accept(receivable);
			receivables.save(receivable);
		});
		notifyAgency(installment.getFromOrgId(), installment.getCampaignId(), notice);
		return 1;
	}

	private int remindPlan(PlanChargeDto charge, LocalDate today) {
		String what = charge.getCampaignTitle() + ": fatura do plano (prestação " + charge.getInstallment() + ") de " + euros(charge.getAmount());
		Notice notice = notice(charge.getDueOn(), today, charge.getReminderSentAt(), charge.getDueNoticeSentAt(), charge.getOverdueNoticeSentAt(), what,
				"Fatura do plano");
		if (notice == null) {
			return 0;
		}
		notice.chargeMark().accept(charge.getId());
		notifyAgency(charge.getAgencyOrgId(), charge.getCampaignId(), notice);
		return 1;
	}

	private Notice notice(LocalDate dueOn, LocalDate today, Instant reminderSentAt, Instant dueNoticeSentAt, Instant overdueNoticeSentAt,
			String what, String subject) {
		if (dueOn.isBefore(today) && overdueNoticeSentAt == null) {
			return new Notice(subject + " em atraso", what + " venceu a " + DATE.format(dueOn) + ". Faça a transferência e dê baixa com o comprovativo.",
					Receivable::markOverdueNoticeSent, planCharges::markOverdueNoticeSent);
		}
		if (dueOn.isEqual(today) && dueNoticeSentAt == null) {
			return new Notice(subject + " vence hoje", what + " vence hoje.", Receivable::markDueNoticeSent, planCharges::markDueNoticeSent);
		}
		if (dueOn.isAfter(today) && reminderSentAt == null) {
			return new Notice(subject + " em breve", what + " vence a " + DATE.format(dueOn) + ".", Receivable::markReminderSent,
					planCharges::markReminderSent);
		}
		return null;
	}

	private void notifyAgency(UUID agencyOrgId, UUID campaignId, Notice notice) {
		receivables.findAgencyAdminIds(agencyOrgId)
				.forEach(userId -> notifications.notify(userId, NotificationTopic.PAYMENTS, notice.title(), notice.body(),
						"/agency/payments/pay/" + campaignId));
	}

	private List<UUID> financeIds() {
		return payouts.findReviewerIds(PaymentResponsibility.VIA_MEDIA, null);
	}

	private static BigDecimal perVehicle(BillableCampaignRowDto campaign) {
		BigDecimal perVehicle = campaign.getMonthlyAmount();
		if (campaign.getPaymentPlanKind() == PaymentPlanKind.SINGLE) {
			perVehicle = campaign.getAmountPerVehicle();
		}
		return perVehicle.setScale(2, RoundingMode.HALF_UP);
	}

	private static Money participantGross(BigDecimal perVehicle, BillableVehicleRowDto group) {
		Money base = Money.euros(perVehicle.multiply(BigDecimal.valueOf(group.getVehicles())));
		if (group.getType() == OrganizationType.FLEET || group.getVatRegime() != VatRegime.EXEMPT) {
			return base.plus(base.times(VAT_RATE));
		}
		return base;
	}

	private static String euros(BigDecimal amount) {
		return amount.setScale(2, RoundingMode.HALF_UP).toPlainString().replace('.', ',') + " €";
	}

	private static LocalDate today() {
		return LocalDate.now(LISBON);
	}

	private record Notice(String title, String body, Consumer<Receivable> installmentMark, Consumer<UUID> chargeMark) {
	}

}
