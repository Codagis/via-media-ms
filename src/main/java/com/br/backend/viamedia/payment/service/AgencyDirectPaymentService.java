package com.br.backend.viamedia.payment.service;

import com.br.backend.viamedia.campaign.enums.PaymentPlanKind;
import com.br.backend.viamedia.commons.exception.InvalidFieldsException;
import com.br.backend.viamedia.commons.exception.ResourceNotFoundException;
import com.br.backend.viamedia.commons.validation.DomainGuard;
import com.br.backend.viamedia.commons.vo.FileReference;
import com.br.backend.viamedia.commons.vo.Iban;
import com.br.backend.viamedia.commons.vo.Money;
import com.br.backend.viamedia.identity.enums.NotificationTopic;
import com.br.backend.viamedia.notification.service.NotificationService;
import com.br.backend.viamedia.organization.enums.OrganizationType;
import com.br.backend.viamedia.organization.enums.VatRegime;
import com.br.backend.viamedia.organization.service.OrganizationQueryService;
import com.br.backend.viamedia.payment.dto.AgencyBatchPaidRequest;
import com.br.backend.viamedia.payment.dto.AgencyPaymentDecisionRequest;
import com.br.backend.viamedia.payment.dto.BatchPaidDto;
import com.br.backend.viamedia.payment.dto.BeneficiaryRowDto;
import com.br.backend.viamedia.payment.dto.DirectBeneficiaryRowDto;
import com.br.backend.viamedia.payment.dto.DirectPayCampaignDto;
import com.br.backend.viamedia.payment.dto.DirectPayLineDto;
import com.br.backend.viamedia.payment.dto.FiscalDocumentDto;
import com.br.backend.viamedia.payment.dto.PaymentFileDto;
import com.br.backend.viamedia.payment.dto.PayoutHistoryDto;
import com.br.backend.viamedia.payment.dto.PayoutLineDto;
import com.br.backend.viamedia.payment.dto.PayoutRequestDto;
import com.br.backend.viamedia.payment.dto.ReceivableDto;
import com.br.backend.viamedia.payment.entity.PaymentBatch;
import com.br.backend.viamedia.payment.entity.PayoutRequest;
import com.br.backend.viamedia.payment.enums.AgencyPaymentDecision;
import com.br.backend.viamedia.payment.enums.PayoutStatus;
import com.br.backend.viamedia.payment.enums.ReceivableLeg;
import com.br.backend.viamedia.payment.enums.ReceivableStatus;
import com.br.backend.viamedia.payment.repository.PaymentBatchRepository;
import com.br.backend.viamedia.payment.repository.PayoutRequestRepository;
import com.br.backend.viamedia.payment.repository.ReceivableRepository;
import com.br.backend.viamedia.payment.vo.StatusActor;
import com.br.backend.viamedia.plan.enums.PlanFeature;
import com.br.backend.viamedia.plan.service.PlanQueryService;
import com.br.backend.viamedia.security.authentication.AuthenticatedUser;
import com.br.backend.viamedia.storage.service.FileConfirmationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/**
 * Pagamentos diretos da agência aos participantes (T-02.10, pacote "só plataforma", US-15.03, US-15.05): os titulares a
 * pagar em cada campanha paga pela agência, os recibos que recebeu, a decisão sobre cada recibo (aceitar, pagar ou
 * recusar com o motivo), a baixa em lote (com as prestações à Via Media) e o ficheiro SEPA, se o plano tiver os
 * "Pagamentos em lote". Só nestas campanhas a agência vê o nome e o IBAN de quem recebe, porque é ela que paga; nunca os
 * contactos nem o nome dos motoristas de uma frota. O que não é da agência responde 404.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 24/12/2026
 */
@Service
@RequiredArgsConstructor
public class AgencyDirectPaymentService {

	private static final ZoneId LISBON = ZoneId.of("Europe/Lisbon");

	private static final DateTimeFormatter REFERENCE = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

	private static final BigDecimal VAT_RATE = new BigDecimal("0.23");

	private static final Set<PayoutStatus> TO_HANDLE = Set.of(PayoutStatus.INVOICE_UPLOADED, PayoutStatus.INVOICE_VALID, PayoutStatus.APPROVED,
			PayoutStatus.FAILED);

	private static final int MAXIMUM_NAME = 70;

	private static final int MAXIMUM_REMITTANCE = 140;

	private static final String NOT_FOUND = "Pagamento não encontrado.";

	private final PayoutRequestRepository payouts;

	private final ReceivableRepository receivables;

	private final PaymentBatchRepository batches;

	private final AgencyPayableService payables;

	private final InstallmentScheduleService schedule;

	private final SepaXmlWriter sepa;

	private final FileConfirmationService files;

	private final NotificationService notifications;

	private final OrganizationQueryService organizations;

	private final PlanQueryService plans;

	private final TransactionTemplate transactions;

	@Transactional(readOnly = true)
	public List<DirectPayCampaignDto> direct(UUID agencyOrgId) {
		List<PayoutRequestDto> requests = requests(agencyOrgId);
		Map<UUID, List<DirectBeneficiaryRowDto>> byCampaign = payouts.findDirectBeneficiaries(agencyOrgId).stream()
				.collect(Collectors.groupingBy(DirectBeneficiaryRowDto::getCampaignId, LinkedHashMap::new, Collectors.toList()));
		return byCampaign.values().stream()
				.map(rows -> new DirectPayCampaignDto(rows.getFirst().getCampaignId(), rows.getFirst().getTitle(),
						rows.stream().map(row -> line(row, requests)).toList()))
				.toList();
	}

	@Transactional(readOnly = true)
	public List<PayoutRequestDto> receipts(AuthenticatedUser principal) {
		return requests(principal.organizationId()).stream()
				.filter(request -> request.getInvoice() != null)
				.sorted(Comparator.comparing((PayoutRequestDto request) -> request.getInvoice().uploadedAt()).reversed())
				.toList();
	}

	public PayoutRequestDto decide(AuthenticatedUser principal, UUID payoutId, AgencyPaymentDecisionRequest request) {
		UUID agencyOrgId = principal.organizationId();
		PayoutRequestDto current = request(agencyOrgId, payoutId);
		String note = Optional.ofNullable(request.note()).map(String::strip).filter(text -> !text.isEmpty()).orElse(null);
		if (request.decision() == AgencyPaymentDecision.REJECT && note == null) {
			throw new InvalidFieldsException(Map.of("note", "Indique o motivo da recusa."));
		}
		FileReference proof = null;
		if (request.decision() == AgencyPaymentDecision.PAY && request.proofFileId() != null) {
			proof = files.readyReference(request.proofFileId(), principal.id());
		}
		StatusActor actor = actor(principal);
		FileReference paidProof = proof;
		transactions.executeWithoutResult(status -> {
			PayoutRequest payout = payouts.findById(payoutId).orElseThrow(() -> new ResourceNotFoundException(NOT_FOUND));
			PayoutStatus before = payout.getStatus();
			switch (request.decision()) {
				case OK -> accept(payout, actor);
				case PAY -> pay(payout, actor, paidProof);
				case REJECT -> reject(payout, actor, note);
			}
			payouts.saveAndFlush(payout);
			notifyBeneficiary(current, before, payout, note);
		});
		return request(agencyOrgId, payoutId);
	}

	public BatchPaidDto batchPaid(AuthenticatedUser principal, AgencyBatchPaidRequest request) {
		UUID agencyOrgId = principal.organizationId();
		Set<UUID> ids = new LinkedHashSet<>(request.ids());
		Map<UUID, PayoutRequestDto> mine = requests(agencyOrgId).stream().collect(Collectors.toMap(PayoutRequestDto::getId, Function.identity()));
		List<PayoutRequestDto> selectedPayouts = new ArrayList<>();
		List<ReceivableDto> selectedInstallments = new ArrayList<>();
		ids.forEach(id -> {
			Optional<PayoutRequestDto> payout = Optional.ofNullable(mine.get(id));
			payout.ifPresent(selectedPayouts::add);
			if (payout.isEmpty()) {
				selectedInstallments.add(receivables.findForAgency(agencyOrgId, ReceivableLeg.AGENCY_TO_PLATFORM, id)
						.orElseThrow(() -> new ResourceNotFoundException(NOT_FOUND)));
			}
		});
		boolean platformToPay = selectedInstallments.stream().anyMatch(installment -> installment.getStatus() != ReceivableStatus.PAID);
		if (platformToPay && request.proofFileId() == null) {
			throw new InvalidFieldsException(Map.of("proofFileId", "Anexe o comprovativo da transferência à Via Media."));
		}
		selectedPayouts.forEach(AgencyDirectPaymentService::requireAccepted);
		FileReference proof = null;
		if (request.proofFileId() != null) {
			proof = files.readyReference(request.proofFileId(), principal.id());
		}
		StatusActor actor = actor(principal);
		FileReference paidProof = proof;
		transactions.executeWithoutResult(status -> {
			selectedPayouts.stream().filter(row -> row.getStatus() != PayoutStatus.PAID).forEach(row -> {
				PayoutRequest payout = payouts.findById(row.getId()).orElseThrow(() -> new ResourceNotFoundException(NOT_FOUND));
				PayoutStatus before = payout.getStatus();
				payout.markPaid(paidProof, actor);
				payouts.saveAndFlush(payout);
				notifyBeneficiary(row, before, payout, null);
			});
			selectedInstallments.forEach(installment -> payables.settlePlatform(installment.getId(), paidProof));
		});
		return new BatchPaidDto(ids.size());
	}

	public PaymentFileDto paymentFile(AuthenticatedUser principal, List<UUID> ids) {
		UUID agencyOrgId = principal.organizationId();
		boolean batchPayments = organizations.planId(agencyOrgId).filter(planId -> plans.includes(planId, PlanFeature.BATCH_PAYMENTS)).isPresent();
		DomainGuard.require(batchPayments, "Os pagamentos em lote não estão incluídos no seu plano.");
		BeneficiaryRowDto agency = payouts.findBeneficiary(agencyOrgId).orElseThrow(() -> new ResourceNotFoundException("Conta não encontrada."));
		DomainGuard.require(agency.getIban() != null,
				"Indique primeiro o IBAN da empresa, em Dados da empresa: é a conta de onde saem as transferências.");
		Map<UUID, PayoutRequestDto> mine = requests(agencyOrgId).stream().collect(Collectors.toMap(PayoutRequestDto::getId, Function.identity()));
		List<PayoutRequestDto> selected = new LinkedHashSet<>(ids).stream()
				.map(id -> Optional.ofNullable(mine.get(id)).orElseThrow(() -> new ResourceNotFoundException(NOT_FOUND)))
				.toList();
		Set<UUID> previousBatches = selected.stream().map(PayoutRequestDto::getBatchId).collect(Collectors.toSet());
		Set<UUID> selectedIds = selected.stream().map(PayoutRequestDto::getId).collect(Collectors.toSet());
		Set<UUID> sameBatch = mine.values().stream()
				.filter(row -> row.getBatchId() != null && previousBatches.contains(row.getBatchId()))
				.map(PayoutRequestDto::getId)
				.collect(Collectors.toSet());
		boolean repeated = previousBatches.size() == 1 && !previousBatches.contains(null) && sameBatch.equals(selectedIds)
				&& selected.stream().allMatch(row -> row.getStatus() == PayoutStatus.PAID);
		if (repeated) {
			return transactions.execute(status -> file(batches.findById(previousBatches.iterator().next())
					.orElseThrow(() -> new ResourceNotFoundException(NOT_FOUND)), agency));
		}
		selected.forEach(row -> {
			DomainGuard.require(row.getStatus() != PayoutStatus.PAID, row.getBeneficiaryName() + ": a prestação " + row.getInstallment() + " já está paga.");
			requireAccepted(row);
			DomainGuard.require(row.getIban() != null, row.getBeneficiaryName() + ": IBAN em falta. Tire-o da seleção.");
		});
		StatusActor actor = actor(principal);
		return transactions.execute(status -> {
			PaymentBatch batch = new PaymentBatch(reference(), agencyOrgId, principal.id(), today().plusDays(1));
			List<PayoutRequest> entities = selected.stream()
					.map(row -> payouts.findById(row.getId()).orElseThrow(() -> new ResourceNotFoundException(NOT_FOUND)))
					.toList();
			Map<UUID, PayoutRequestDto> rows = selected.stream().collect(Collectors.toMap(PayoutRequestDto::getId, Function.identity()));
			entities.forEach(payout -> batch.addPayout(payout, cut(rows.get(payout.getId()).getBeneficiaryName(), MAXIMUM_NAME),
					cut(rows.get(payout.getId()).getCampaignTitle() + " (prestação " + payout.getInstallment() + ")", MAXIMUM_REMITTANCE)));
			batch.exportForDownload();
			batch.markPaid(null);
			batches.saveAndFlush(batch);
			entities.forEach(payout -> {
				PayoutStatus before = payout.getStatus();
				payout.markPaid(null, actor);
				payouts.saveAndFlush(payout);
				notifyBeneficiary(rows.get(payout.getId()), before, payout, null);
			});
			return file(batch, agency);
		});
	}

	private DirectPayLineDto line(DirectBeneficiaryRowDto row, List<PayoutRequestDto> requests) {
		BigDecimal perVehicle = row.getMonthlyAmount();
		if (row.getPaymentPlanKind() == PaymentPlanKind.SINGLE) {
			perVehicle = row.getAmountPerVehicle();
		}
		Money base = Money.euros(perVehicle.setScale(2, RoundingMode.HALF_UP).multiply(BigDecimal.valueOf(row.getVehicles())));
		Money vat = Money.ZERO;
		if (row.getType() == OrganizationType.FLEET || row.getVatRegime() != VatRegime.EXEMPT) {
			vat = base.times(VAT_RATE);
		}
		List<PayoutRequestDto> mine = requests.stream()
				.filter(request -> request.getCampaignId().equals(row.getCampaignId()) && request.getBeneficiaryOrgId().equals(row.getOrganizationId()))
				.toList();
		Set<Integer> taken = mine.stream()
				.filter(request -> request.getStatus() != PayoutStatus.REJECTED)
				.map(PayoutRequestDto::getInstallment)
				.collect(Collectors.toSet());
		List<LocalDate> dates = schedule.dates(row.getPaymentPlanKind(), row.getPaymentDate(), row.getPaymentDay(), row.getStartsOn(), row.getEndsOn());
		LocalDate next = IntStream.rangeClosed(1, dates.size())
				.filter(number -> !taken.contains(number))
				.mapToObj(number -> dates.get(number - 1))
				.findFirst()
				.orElse(null);
		PayoutRequestDto pending = mine.stream().filter(request -> TO_HANDLE.contains(request.getStatus())).findFirst().orElse(null);
		return new DirectPayLineDto(row.getOrganizationId(), row.getName(), row.getType(), row.getIban(), row.getVehicles(), base.amount(), vat.amount(),
				next, pending);
	}

	private List<PayoutRequestDto> requests(UUID agencyOrgId) {
		Map<UUID, List<PayoutLineDto>> lines = payouts.findLinesForPayerAgency(agencyOrgId).stream()
				.collect(Collectors.groupingBy(PayoutLineDto::getPayoutId));
		Map<UUID, List<PayoutHistoryDto>> history = payouts.findHistoryForPayerAgency(agencyOrgId).stream()
				.collect(Collectors.groupingBy(PayoutHistoryDto::getPayoutId));
		List<PayoutRequestDto> requests = payouts.findForPayerAgency(agencyOrgId);
		requests.forEach(request -> {
			request.setLines(lines.getOrDefault(request.getId(), List.of()));
			request.setHistory(history.getOrDefault(request.getId(), List.of()));
			request.setInvoice(invoiceOf(request));
		});
		return requests;
	}

	private PayoutRequestDto request(UUID agencyOrgId, UUID payoutId) {
		return requests(agencyOrgId).stream()
				.filter(request -> request.getId().equals(payoutId))
				.findFirst()
				.orElseThrow(() -> new ResourceNotFoundException(NOT_FOUND));
	}

	private static void accept(PayoutRequest payout, StatusActor actor) {
		requireInvoice(payout);
		if (payout.getStatus() == PayoutStatus.INVOICE_UPLOADED) {
			payout.validateInvoice(actor);
		}
		if (payout.getStatus() == PayoutStatus.INVOICE_VALID || payout.getStatus() == PayoutStatus.FAILED) {
			payout.approve(actor);
		}
	}

	private static void pay(PayoutRequest payout, StatusActor actor, FileReference proof) {
		accept(payout, actor);
		if (payout.getStatus() == PayoutStatus.APPROVED) {
			payout.markPaid(proof, actor);
		}
	}

	private static void reject(PayoutRequest payout, StatusActor actor, String note) {
		if (payout.getStatus() == PayoutStatus.AWAITING_INVOICE) {
			return;
		}
		DomainGuard.require(payout.getStatus() == PayoutStatus.INVOICE_UPLOADED, "Só se recusa um recibo que ainda não foi aceite.");
		payout.rejectInvoice(actor, note);
	}

	private static void requireInvoice(PayoutRequest payout) {
		boolean received = payout.getStatus() != PayoutStatus.REQUESTED && payout.getStatus() != PayoutStatus.AWAITING_INVOICE
				&& payout.getStatus() != PayoutStatus.REJECTED;
		DomainGuard.require(received, "O participante ainda não enviou o recibo.");
	}

	private static void requireAccepted(PayoutRequestDto row) {
		boolean accepted = row.getStatus() == PayoutStatus.APPROVED || row.getStatus() == PayoutStatus.PAID;
		DomainGuard.require(accepted, row.getBeneficiaryName() + ": o recibo da prestação " + row.getInstallment() + " ainda não foi aceite.");
	}

	private void notifyBeneficiary(PayoutRequestDto row, PayoutStatus before, PayoutRequest payout, String note) {
		if (before == payout.getStatus()) {
			return;
		}
		String what = row.getCampaignTitle() + ", prestação " + row.getInstallment();
		String title = "Recibo aceite";
		String body = row.getPayerName() + " aceitou o recibo (" + what + "). O pagamento segue em breve.";
		if (payout.getStatus() == PayoutStatus.PAID) {
			title = "Pagamento feito";
			body = row.getPayerName() + " pagou " + euros(payout.netAmount().amount()) + " (" + what + ").";
		}
		if (payout.getStatus() == PayoutStatus.AWAITING_INVOICE) {
			title = "Recibo recusado";
			body = row.getPayerName() + " recusou o recibo (" + what + "): " + note + " Envie o recibo corrigido no mesmo pedido.";
		}
		String link = "/driver/payments";
		if (row.getBeneficiaryType() == OrganizationType.FLEET) {
			link = "/fleet/payments/receive";
		}
		String notificationTitle = title;
		String notificationBody = body;
		String notificationLink = link;
		payouts.findBeneficiaryUserIds(row.getBeneficiaryOrgId())
				.forEach(userId -> notifications.notify(userId, NotificationTopic.PAYMENTS, notificationTitle, notificationBody, notificationLink));
	}

	private PaymentFileDto file(PaymentBatch batch, BeneficiaryRowDto agency) {
		return new PaymentFileDto(batch.getReference() + ".xml", sepa.write(batch, cut(agency.getName(), MAXIMUM_NAME), Iban.of(agency.getIban())));
	}

	private StatusActor actor(AuthenticatedUser principal) {
		return new StatusActor(principal.id(), payouts.findUserName(principal.id()).orElse(principal.email()));
	}

	private static FiscalDocumentDto invoiceOf(PayoutRequestDto request) {
		if (request.getInvoiceType() == null) {
			return null;
		}
		return new FiscalDocumentDto(request.getInvoiceType(), request.getInvoiceFileId(), request.getInvoiceFileName(), request.getInvoiceNumber(),
				request.getInvoiceAmount(), request.getInvoiceUploadedAt());
	}

	private static String reference() {
		return "VM-" + REFERENCE.format(Instant.now().atZone(LISBON)) + "-" + Integer.toHexString(ThreadLocalRandom.current().nextInt(0x100000, 0xFFFFFF));
	}

	private static String cut(String text, int maximum) {
		String value = Objects.requireNonNullElse(text, "");
		return value.substring(0, Math.min(maximum, value.length()));
	}

	private static String euros(BigDecimal amount) {
		return amount.setScale(2, RoundingMode.HALF_UP).toPlainString().replace('.', ',') + " €";
	}

	private static LocalDate today() {
		return LocalDate.now(LISBON);
	}

}
