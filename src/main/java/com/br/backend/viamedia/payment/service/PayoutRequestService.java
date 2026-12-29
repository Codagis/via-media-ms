package com.br.backend.viamedia.payment.service;

import com.br.backend.viamedia.campaign.enums.CampaignStatus;
import com.br.backend.viamedia.campaign.enums.PaymentPlanKind;
import com.br.backend.viamedia.campaign.enums.PaymentResponsibility;
import com.br.backend.viamedia.campaign.service.PricingService;
import com.br.backend.viamedia.commons.exception.DomainRuleViolationException;
import com.br.backend.viamedia.commons.exception.ResourceNotFoundException;
import com.br.backend.viamedia.commons.vo.DateRange;
import com.br.backend.viamedia.commons.vo.FileReference;
import com.br.backend.viamedia.commons.vo.Iban;
import com.br.backend.viamedia.commons.vo.LicensePlate;
import com.br.backend.viamedia.commons.vo.Money;
import com.br.backend.viamedia.identity.enums.NotificationTopic;
import com.br.backend.viamedia.notification.service.NotificationService;
import com.br.backend.viamedia.organization.enums.OrganizationType;
import com.br.backend.viamedia.organization.enums.VatRegime;
import com.br.backend.viamedia.payment.dto.BeneficiaryRowDto;
import com.br.backend.viamedia.payment.dto.FiscalDocumentDto;
import com.br.backend.viamedia.payment.dto.PaymentCampaignDto;
import com.br.backend.viamedia.payment.dto.PayoutCampaignRowDto;
import com.br.backend.viamedia.payment.dto.PayoutEligibilityDto;
import com.br.backend.viamedia.payment.dto.PayoutHistoryDto;
import com.br.backend.viamedia.payment.dto.PayoutInstallmentRowDto;
import com.br.backend.viamedia.payment.dto.PayoutLineDto;
import com.br.backend.viamedia.payment.dto.PayoutRequestCreateRequest;
import com.br.backend.viamedia.payment.dto.PayoutRequestDto;
import com.br.backend.viamedia.payment.entity.PayoutRequest;
import com.br.backend.viamedia.payment.enums.FiscalDocumentType;
import com.br.backend.viamedia.payment.enums.PayoutStatus;
import com.br.backend.viamedia.payment.repository.PayoutRequestRepository;
import com.br.backend.viamedia.payment.vo.FiscalDocument;
import com.br.backend.viamedia.payment.vo.PayoutAmount;
import com.br.backend.viamedia.payment.vo.StatusActor;
import com.br.backend.viamedia.security.authentication.AuthenticatedUser;
import com.br.backend.viamedia.storage.service.FileConfirmationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/**
 * Pagamentos a receber das frotas e dos independentes (T-04.04, US-15.01, US-15.02, US-15.06). As prestações saem do
 * plano de pagamento da campanha (uma única ou uma por mês, PA-05) e calculam-se na hora: a próxima pode ser pedida com
 * um carro instalado, a campanha ativa, em remoção ou concluída, o IBAN validado e a data já chegada. A frota recebe num
 * só pedido o valor de todos os carros, com IVA a 23%; o independente o do próprio carro, com IVA salvo se for isento.
 * Sem retenção na fonte (❓ P2/P9). No reenvio de um recibo recusado, o documento tem o valor e os carros do pedido
 * original; um carro instalado entretanto entra numa prestação seguinte. A conta vem sempre da sessão.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 24/12/2026
 */
@Service
@RequiredArgsConstructor
public class PayoutRequestService {

	private static final ZoneId LISBON = ZoneId.of("Europe/Lisbon");

	private static final BigDecimal VAT_RATE = new BigDecimal("0.23");

	private static final String VIA_MEDIA = "Via Media, Lda.";

	private static final Set<CampaignStatus> PAYABLE_CAMPAIGN = Set.of(CampaignStatus.ACTIVE, CampaignStatus.REMOVING, CampaignStatus.COMPLETED);

	private static final String NOT_FOUND = "Campanha não encontrada.";

	private final PayoutRequestRepository payouts;

	private final PricingService pricing;

	private final FileConfirmationService files;

	private final NotificationService notifications;

	private final TransactionTemplate transactions;

	@Transactional(readOnly = true)
	public List<PayoutRequestDto> list(AuthenticatedUser principal) {
		UUID organizationId = principal.organizationId();
		Map<UUID, List<PayoutLineDto>> lines = payouts.findLines(organizationId).stream()
				.collect(Collectors.groupingBy(PayoutLineDto::getPayoutId));
		Map<UUID, List<PayoutHistoryDto>> history = payouts.findHistory(organizationId).stream()
				.collect(Collectors.groupingBy(PayoutHistoryDto::getPayoutId));
		List<PayoutRequestDto> requests = payouts.findForBeneficiary(organizationId);
		requests.forEach(request -> {
			request.setLines(lines.getOrDefault(request.getId(), List.of()));
			request.setHistory(history.getOrDefault(request.getId(), List.of()));
			request.setInvoice(invoiceOf(request));
		});
		return requests;
	}

	@Transactional(readOnly = true)
	public List<PayoutEligibilityDto> eligibility(AuthenticatedUser principal) {
		Context context = context(principal.organizationId());
		return context.campaigns().stream()
				.filter(campaign -> !context.vehicles(campaign.getCampaignId()).isEmpty())
				.map(campaign -> eligibility(context, campaign))
				.filter(eligibility -> eligibility.installment() != null || !isCompleted(context, eligibility.campaignId()))
				.toList();
	}

	@Transactional(readOnly = true)
	public List<PaymentCampaignDto> campaigns(AuthenticatedUser principal) {
		Context context = context(principal.organizationId());
		return context.campaigns().stream().map(campaign -> {
			List<PayoutInstallmentRowDto> mine = context.installments(campaign.getCampaignId()).stream()
					.filter(installment -> installment.getStatus() != PayoutStatus.REJECTED)
					.toList();
			boolean nothingLeft = eligibility(context, campaign).installment() == null;
			PaymentCampaignDto dto = new PaymentCampaignDto();
			dto.setCampaignId(campaign.getCampaignId());
			dto.setTitle(campaign.getTitle());
			dto.setPaymentBy(campaign.getPaymentBy());
			dto.setPayerName(payerName(campaign));
			dto.setAgencyName(campaign.getAgencyName());
			dto.setReceiveDone(nothingLeft && !mine.isEmpty() && mine.stream().allMatch(installment -> installment.getStatus() == PayoutStatus.PAID));
			return dto;
		}).toList();
	}

	public PayoutRequestDto request(AuthenticatedUser principal, PayoutRequestCreateRequest request) {
		UUID organizationId = principal.organizationId();
		Optional<UUID> repeated = payouts.findByInvoiceFile(organizationId, request.invoiceFileId());
		if (repeated.isPresent()) {
			return find(principal, repeated.get());
		}
		Context context = context(organizationId);
		PayoutCampaignRowDto campaign = context.campaigns().stream()
				.filter(candidate -> candidate.getCampaignId().equals(request.campaignId()))
				.findFirst()
				.orElseThrow(() -> new ResourceNotFoundException(NOT_FOUND));
		PayoutEligibilityDto eligibility = eligibility(context, campaign);
		if (!eligibility.eligible()) {
			throw new DomainRuleViolationException(String.join(" ", eligibility.reasons()));
		}
		FileReference file = files.readyReference(request.invoiceFileId(), principal.id());
		StatusActor actor = new StatusActor(principal.id(), payouts.findUserName(principal.id()).orElse(principal.email()));
		Money gross = Money.euros(eligibility.estimatedAmount()).plus(Money.euros(eligibility.vatAmount()));
		UUID payoutId = transactions.execute(status -> {
			PayoutRequest payout = resend(context, campaign.getCampaignId())
					.flatMap(row -> payouts.findById(row.getId()))
					.orElseGet(() -> open(context, campaign, eligibility, actor));
			payout.uploadInvoice(FiscalDocument.uploadedNow(documentType(context.beneficiary()), file, request.invoiceNumber().strip(), gross), actor);
			payouts.saveAndFlush(payout);
			notifyReviewers(context, campaign, payout, gross);
			return payout.getId();
		});
		return find(principal, payoutId);
	}

	private PayoutRequest open(Context context, PayoutCampaignRowDto campaign, PayoutEligibilityDto eligibility, StatusActor actor) {
		int installment = eligibility.installment();
		Money base = Money.euros(eligibility.estimatedAmount());
		PayoutAmount amount = PayoutAmount.exempt(base);
		if (chargesVat(context.beneficiary())) {
			amount = PayoutAmount.of(base, VAT_RATE, Money.ZERO);
		}
		UUID payerOrgId = null;
		if (campaign.getPaymentBy() == PaymentResponsibility.AGENCY) {
			payerOrgId = campaign.getAgencyOrgId();
		}
		PayoutRequest payout = new PayoutRequest(context.beneficiary().getId(), campaign.getCampaignId(), (short) installment,
				period(campaign, installment), eligibility.nextAllowedAt(), amount, campaign.getPaymentBy(), payerOrgId);
		if (campaign.getPaymentBy() == PaymentResponsibility.AGENCY) {
			payout.markFundsReceived();
		}
		eligibility.lines().forEach(line -> payout.addLine(line.getCampaignVehicleId(), LicensePlate.of(line.getPlate()), Money.euros(line.getAmount())));
		payout.requestInvoice(Iban.of(context.beneficiary().getIban()), actor);
		return payout;
	}

	private PayoutEligibilityDto eligibility(Context context, PayoutCampaignRowDto campaign) {
		BeneficiaryRowDto beneficiary = context.beneficiary();
		List<PayoutLineDto> vehicles = context.vehicles(campaign.getCampaignId());
		List<LocalDate> dates = installmentDates(campaign);
		Optional<PayoutInstallmentRowDto> resend = resend(context, campaign.getCampaignId());
		Set<Integer> taken = context.installments(campaign.getCampaignId()).stream()
				.filter(installment -> installment.getStatus() != PayoutStatus.REJECTED)
				.map(PayoutInstallmentRowDto::getInstallment)
				.collect(Collectors.toSet());
		Optional<Integer> next = resend.map(PayoutInstallmentRowDto::getInstallment)
				.or(() -> IntStream.rangeClosed(1, dates.size()).boxed().filter(number -> !taken.contains(number)).findFirst());
		Optional<LocalDate> nextDate = resend.map(PayoutInstallmentRowDto::getDueOn).or(() -> next.map(number -> dates.get(number - 1)));

		List<String> reasons = new ArrayList<>();
		if (beneficiary.getType() != OrganizationType.FLEET && beneficiary.getType() != OrganizationType.INDEPENDENT) {
			reasons.add("Só frotas e motoristas independentes pedem pagamento.");
		}
		if (vehicles.isEmpty()) {
			reasons.add("Nenhum veículo instalado nesta campanha.");
		}
		if (!PAYABLE_CAMPAIGN.contains(campaign.getStatus())) {
			reasons.add("A campanha ainda não está ativa.");
		}
		if (beneficiary.getIban() == null) {
			reasons.add("Falta o IBAN validado pela Via Media.");
		}
		if (next.isEmpty()) {
			reasons.add("Todas as prestações desta campanha já foram pedidas.");
		}
		if (nextDate.filter(date -> date.isAfter(today())).isPresent()) {
			reasons.add("A data desta prestação ainda não chegou.");
		}

		BigDecimal perVehicle = campaign.getMonthlyAmount();
		if (campaign.getPaymentPlanKind() == PaymentPlanKind.SINGLE) {
			perVehicle = campaign.getAmountPerVehicle();
		}
		BigDecimal lineAmount = perVehicle.setScale(2, RoundingMode.HALF_UP);
		List<PayoutLineDto> lines = vehicles.stream().map(vehicle -> {
			PayoutLineDto line = new PayoutLineDto();
			line.setCampaignVehicleId(vehicle.getCampaignVehicleId());
			line.setPlate(vehicle.getPlate());
			line.setDriverName(vehicle.getDriverName());
			line.setAmount(lineAmount);
			return line;
		}).toList();
		BigDecimal estimated = lineAmount.multiply(BigDecimal.valueOf(lines.size()));
		BigDecimal vat = BigDecimal.ZERO.setScale(2);
		if (chargesVat(beneficiary)) {
			vat = Money.euros(estimated).times(VAT_RATE).amount();
		}
		if (resend.isPresent()) {
			lines = context.lines(resend.get().getId());
			estimated = resend.get().getAmount();
			vat = resend.get().getVatAmount();
		}
		return new PayoutEligibilityDto(campaign.getCampaignId(), campaign.getTitle(), payerName(campaign),
				reasons.isEmpty() && estimated.signum() > 0, List.copyOf(reasons), nextDate.orElse(null), next.orElse(null), dates.size(),
				estimated, vat, lines);
	}

	private List<LocalDate> installmentDates(PayoutCampaignRowDto campaign) {
		if (campaign.getPaymentPlanKind() == PaymentPlanKind.SINGLE) {
			return List.of(campaign.getPaymentDate());
		}
		int months = pricing.months(new DateRange(campaign.getStartsOn(), campaign.getEndsOn()));
		return IntStream.rangeClosed(1, months)
				.mapToObj(offset -> {
					LocalDate month = campaign.getStartsOn().withDayOfMonth(1).plusMonths(offset);
					return month.withDayOfMonth(Math.min(campaign.getPaymentDay(), month.lengthOfMonth()));
				})
				.toList();
	}

	private static DateRange period(PayoutCampaignRowDto campaign, int installment) {
		if (campaign.getPaymentPlanKind() == PaymentPlanKind.SINGLE) {
			return new DateRange(campaign.getStartsOn(), campaign.getEndsOn());
		}
		LocalDate from = campaign.getStartsOn().plusMonths(installment - 1L);
		LocalDate to = campaign.getStartsOn().plusMonths(installment).minusDays(1);
		if (to.isAfter(campaign.getEndsOn())) {
			to = campaign.getEndsOn();
		}
		if (from.isAfter(to)) {
			from = to;
		}
		return new DateRange(from, to);
	}

	private Optional<PayoutInstallmentRowDto> resend(Context context, UUID campaignId) {
		return context.installments(campaignId).stream()
				.filter(installment -> installment.getStatus() == PayoutStatus.AWAITING_INVOICE)
				.findFirst();
	}

	private PayoutRequestDto find(AuthenticatedUser principal, UUID payoutId) {
		return list(principal).stream()
				.filter(request -> request.getId().equals(payoutId))
				.findFirst()
				.orElseThrow(() -> new ResourceNotFoundException(NOT_FOUND));
	}

	private void notifyReviewers(Context context, PayoutCampaignRowDto campaign, PayoutRequest payout, Money gross) {
		String document = "fatura-recibo";
		if (documentType(context.beneficiary()) == FiscalDocumentType.FREELANCE_RECEIPT) {
			document = "recibo verde";
		}
		String area = "/admin/payments/pay/";
		if (campaign.getPaymentBy() == PaymentResponsibility.AGENCY) {
			area = "/agency/payments/pay/";
		}
		String body = context.beneficiary().getName() + ": " + document + " de " + gross.amount().toPlainString().replace('.', ',') + " € ("
				+ campaign.getTitle() + ", prestação " + payout.getInstallment() + ").";
		String link = area + campaign.getCampaignId();
		payouts.findReviewerIds(campaign.getPaymentBy(), campaign.getAgencyOrgId())
				.forEach(userId -> notifications.notify(userId, NotificationTopic.PAYMENTS, "Recibo para conferir", body, link));
	}

	private Context context(UUID organizationId) {
		BeneficiaryRowDto beneficiary = payouts.findBeneficiary(organizationId).orElseThrow(() -> new ResourceNotFoundException("Conta não encontrada."));
		return new Context(beneficiary, payouts.findPayoutCampaigns(organizationId),
				payouts.findPayableVehicles(organizationId).stream().collect(Collectors.groupingBy(PayoutLineDto::getCampaignId)),
				payouts.findInstallments(organizationId).stream().collect(Collectors.groupingBy(PayoutInstallmentRowDto::getCampaignId)),
				payouts.findLines(organizationId).stream().collect(Collectors.groupingBy(PayoutLineDto::getPayoutId)));
	}

	private static boolean isCompleted(Context context, UUID campaignId) {
		return context.campaigns().stream()
				.anyMatch(campaign -> campaign.getCampaignId().equals(campaignId) && campaign.getStatus() == CampaignStatus.COMPLETED);
	}

	private static FiscalDocumentDto invoiceOf(PayoutRequestDto request) {
		if (request.getInvoiceType() == null) {
			return null;
		}
		return new FiscalDocumentDto(request.getInvoiceType(), request.getInvoiceFileId(), request.getInvoiceFileName(), request.getInvoiceNumber(),
				request.getInvoiceAmount(), request.getInvoiceUploadedAt());
	}

	private static String payerName(PayoutCampaignRowDto campaign) {
		if (campaign.getPaymentBy() == PaymentResponsibility.AGENCY) {
			return campaign.getAgencyName();
		}
		return VIA_MEDIA;
	}

	private static boolean chargesVat(BeneficiaryRowDto beneficiary) {
		return beneficiary.getType() == OrganizationType.FLEET || beneficiary.getVatRegime() != VatRegime.EXEMPT;
	}

	private static FiscalDocumentType documentType(BeneficiaryRowDto beneficiary) {
		if (beneficiary.getType() == OrganizationType.FLEET) {
			return FiscalDocumentType.INVOICE_RECEIPT;
		}
		return FiscalDocumentType.FREELANCE_RECEIPT;
	}

	private static LocalDate today() {
		return LocalDate.now(LISBON);
	}

	private record Context(BeneficiaryRowDto beneficiary, List<PayoutCampaignRowDto> campaigns, Map<UUID, List<PayoutLineDto>> vehiclesByCampaign,
			Map<UUID, List<PayoutInstallmentRowDto>> installmentsByCampaign, Map<UUID, List<PayoutLineDto>> linesByPayout) {

		List<PayoutLineDto> vehicles(UUID campaignId) {
			return vehiclesByCampaign.getOrDefault(campaignId, List.of());
		}

		List<PayoutInstallmentRowDto> installments(UUID campaignId) {
			return installmentsByCampaign.getOrDefault(campaignId, List.of());
		}

		List<PayoutLineDto> lines(UUID payoutId) {
			return linesByPayout.getOrDefault(payoutId, List.of());
		}

	}

}
