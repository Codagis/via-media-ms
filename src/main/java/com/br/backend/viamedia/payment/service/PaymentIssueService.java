package com.br.backend.viamedia.payment.service;

import com.br.backend.viamedia.commons.dto.PageResponse;
import com.br.backend.viamedia.commons.exception.InvalidFieldsException;
import com.br.backend.viamedia.commons.exception.ResourceConflictException;
import com.br.backend.viamedia.commons.exception.ResourceNotFoundException;
import com.br.backend.viamedia.commons.vo.FileReference;
import com.br.backend.viamedia.identity.enums.NotificationTopic;
import com.br.backend.viamedia.notification.service.NotificationService;
import com.br.backend.viamedia.payment.dto.IssueMessageRequest;
import com.br.backend.viamedia.payment.dto.IssueRecipientDto;
import com.br.backend.viamedia.payment.dto.IssueViewer;
import com.br.backend.viamedia.payment.dto.PaymentIssueDetailDto;
import com.br.backend.viamedia.payment.dto.PaymentIssueDto;
import com.br.backend.viamedia.payment.dto.PaymentIssueFilter;
import com.br.backend.viamedia.payment.dto.PaymentTargetDto;
import com.br.backend.viamedia.payment.dto.ReportPaymentIssueRequest;
import com.br.backend.viamedia.payment.entity.PaymentIssue;
import com.br.backend.viamedia.payment.enums.IssueKind;
import com.br.backend.viamedia.payment.enums.IssueReason;
import com.br.backend.viamedia.payment.enums.IssueSide;
import com.br.backend.viamedia.payment.enums.IssueStatus;
import com.br.backend.viamedia.payment.enums.PayoutStatus;
import com.br.backend.viamedia.payment.repository.PaymentIssueRepository;
import com.br.backend.viamedia.payment.vo.StatusActor;
import com.br.backend.viamedia.security.authentication.AuthenticatedUser;
import com.br.backend.viamedia.storage.service.FileConfirmationService;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Problemas com pagamentos (T-01.03, US-15.07, US-18.02): quem recebe abre um problema com um pagamento já feito (não
 * recebeu, valor diferente ou outro) e quem paga abre um por recibo recusado; as duas partes conversam (texto até 2000
 * caracteres e anexos), podem pedir ajuda à Via Media (o problema fica {@code ESCALATED} e aparece ao Financeiro e à
 * Administração, T-08.12) e dão o problema por resolvido, com nota. Cada passo avisa as outras pessoas da conversa.
 * Quem não é parte do pagamento recebe 404. Os anexos são confirmados fora da transação (RNF-08).
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 11/12/2026
 */
@Service
@RequiredArgsConstructor
public class PaymentIssueService {

	private static final String ISSUE_NOT_FOUND = "Problema não encontrado.";

	private static final String ALREADY_RESOLVED = "Este problema já está resolvido.";

	private static final Set<IssueReason> RECEIVER_REASONS = Set.of(IssueReason.NOT_RECEIVED, IssueReason.WRONG_AMOUNT, IssueReason.OTHER);

	private static final String ATTACHMENT_ONLY_TEXT = "Enviou um anexo.";

	private static final int PREVIEW_LENGTH = 120;

	private final PaymentIssueRepository issues;

	private final NotificationService notifications;

	private final FileConfirmationService files;

	private final TransactionTemplate transactions;

	public PageResponse<PaymentIssueDto> list(AuthenticatedUser principal, PaymentIssueFilter filter, Pageable pageable) {
		return PageResponse.of(issues.findVisible(IssueViewer.of(principal), filter, pageable));
	}

	public PaymentIssueDetailDto detail(AuthenticatedUser principal, IssueKind kind, UUID targetId) {
		PaymentIssue issue = issues.findFirstByKindAndTargetIdOrderByCreatedAtDesc(kind, targetId)
				.orElseThrow(() -> new ResourceNotFoundException(ISSUE_NOT_FOUND));
		return detail(IssueViewer.of(principal), issue.getId());
	}

	public PaymentIssueDetailDto report(AuthenticatedUser principal, ReportPaymentIssueRequest request) {
		IssueViewer viewer = IssueViewer.of(principal);
		PaymentTargetDto target = issues.findTarget(viewer, request.kind(), request.id())
				.filter(found -> found.getMe() != null)
				.orElseThrow(() -> new ResourceNotFoundException("Pagamento não encontrado."));
		requireReportable(target, request);
		StatusActor actor = actorOf(principal);
		UUID issueId = transactions.execute(status -> {
			PaymentIssue issue = new PaymentIssue(target.getKind(), target.getTargetId(), target.getCampaignId(), request.reason(), request.note(),
					target.getMe(), principal.id());
			Optional.ofNullable(issue.getNote()).ifPresent(note -> issue.reply(actor, target.getMe(), note, null));
			PaymentIssue saved = saveNew(issue);
			notifyOthers(saved, actor, target.getMe(), "Problema com um pagamento",
					actor.name() + " reportou um problema com um pagamento: " + saved.getReason().getLabel().toLowerCase() + ". Responda na conversa.");
			return saved.getId();
		});
		return detail(viewer, issueId);
	}

	public PaymentIssueDetailDto sendMessage(AuthenticatedUser principal, IssueKind kind, UUID targetId, IssueMessageRequest request) {
		Participation participation = participation(principal, kind, targetId);
		String text = Optional.ofNullable(request.text()).map(String::strip).filter(written -> !written.isEmpty()).orElse(null);
		if (text == null && request.fileId() == null) {
			throw new InvalidFieldsException(Map.of("text", "Escreva a mensagem ou anexe um ficheiro."));
		}
		FileReference attachment = Optional.ofNullable(request.fileId()).map(fileId -> files.readyReference(fileId, principal.id())).orElse(null);
		StatusActor actor = actorOf(principal);
		String messageText = Optional.ofNullable(text).orElse(ATTACHMENT_ONLY_TEXT);
		transactions.executeWithoutResult(status -> {
			PaymentIssue issue = openIssue(participation.issueId());
			issue.reply(actor, participation.side(), messageText, attachment);
			issues.saveAndFlush(issue);
			notifyOthers(issue, actor, participation.side(), "Nova mensagem num problema", actor.name() + ": " + preview(messageText));
		});
		return detail(participation.viewer(), participation.issueId());
	}

	public PaymentIssueDetailDto escalate(AuthenticatedUser principal, IssueKind kind, UUID targetId, String note) {
		Participation participation = participation(principal, kind, targetId);
		if (participation.issue().isPlatformIsParty()) {
			throw new ResourceConflictException("Este pagamento já é com a Via Media: escreva na conversa.");
		}
		if (participation.issue().getEscalatedAt() != null) {
			throw new ResourceConflictException("A Via Media já foi chamada a ajudar.");
		}
		StatusActor actor = actorOf(principal);
		transactions.executeWithoutResult(status -> {
			PaymentIssue issue = openIssue(participation.issueId());
			issue.escalate(actor, participation.side(), note);
			issues.saveAndFlush(issue);
			notifyOthers(issue, actor, participation.side(), "Pedido de ajuda num pagamento", actor.name() + " pediu ajuda à Via Media num problema com um pagamento.");
		});
		return detail(participation.viewer(), participation.issueId());
	}

	public PaymentIssueDetailDto resolve(AuthenticatedUser principal, IssueKind kind, UUID targetId, String note) {
		Participation participation = participation(principal, kind, targetId);
		boolean noteMissing = Optional.ofNullable(note).filter(written -> !written.isBlank()).isEmpty();
		if (participation.side() == IssueSide.PLATFORM && noteMissing) {
			throw new InvalidFieldsException(Map.of("note", "Escreva a nota com a decisão da Via Media."));
		}
		StatusActor actor = actorOf(principal);
		transactions.executeWithoutResult(status -> {
			PaymentIssue issue = openIssue(participation.issueId());
			issue.resolve(actor, participation.side(), note);
			issues.saveAndFlush(issue);
			notifyOthers(issue, actor, participation.side(), "Problema resolvido", actor.name() + " marcou como resolvido um problema com um pagamento.");
		});
		return detail(participation.viewer(), participation.issueId());
	}

	private void requireReportable(PaymentTargetDto target, ReportPaymentIssueRequest request) {
		if (target.getMe() == IssueSide.REPORTER) {
			requireReceiverReport(target, request);
		}
		if (target.getMe() != IssueSide.REPORTER) {
			requirePayerReport(target, request);
		}
		if (request.reason() == IssueReason.OTHER && Optional.ofNullable(request.note()).filter(note -> !note.isBlank()).isEmpty()) {
			throw new InvalidFieldsException(Map.of("note", "Descreva o problema."));
		}
		if (issues.existsByKindAndTargetIdAndStatusNot(target.getKind(), target.getTargetId(), IssueStatus.RESOLVED)) {
			throw new ResourceConflictException("Já há um problema por resolver neste pagamento: abra a conversa em Problemas.");
		}
	}

	private static void requireReceiverReport(PaymentTargetDto target, ReportPaymentIssueRequest request) {
		if (!RECEIVER_REASONS.contains(request.reason())) {
			throw new InvalidFieldsException(Map.of("reason", "Escolha: não recebi, valor diferente ou outro."));
		}
		if (!target.isPaid()) {
			throw new ResourceConflictException("Só se reporta um problema depois de o pagamento ser feito.");
		}
	}

	private static void requirePayerReport(PaymentTargetDto target, ReportPaymentIssueRequest request) {
		boolean rejectedReceipt = target.getKind() == IssueKind.PAYOUT && request.reason() == IssueReason.RECEIPT_REJECTED;
		if (!rejectedReceipt) {
			throw new InvalidFieldsException(Map.of("reason", "Quem paga só abre um problema por recibo recusado."));
		}
		if (!PayoutStatus.REJECTED.name().equals(target.getTargetStatus())) {
			throw new ResourceConflictException("Só se abre um problema por recibo recusado depois de recusar o recibo.");
		}
	}

	private PaymentIssue saveNew(PaymentIssue issue) {
		try {
			return issues.saveAndFlush(issue);
		}
		catch (DataIntegrityViolationException exception) {
			throw new ResourceConflictException("Já há um problema por resolver neste pagamento: abra a conversa em Problemas.");
		}
	}

	private Participation participation(AuthenticatedUser principal, IssueKind kind, UUID targetId) {
		IssueViewer viewer = IssueViewer.of(principal);
		PaymentIssue latest = issues.findFirstByKindAndTargetIdOrderByCreatedAtDesc(kind, targetId)
				.orElseThrow(() -> new ResourceNotFoundException(ISSUE_NOT_FOUND));
		PaymentIssueDto visible = issues.findVisible(viewer, latest.getId()).orElseThrow(() -> new ResourceNotFoundException(ISSUE_NOT_FOUND));
		if (visible.getStatus().isClosed()) {
			throw new ResourceConflictException(ALREADY_RESOLVED);
		}
		return new Participation(viewer, visible);
	}

	private PaymentIssue openIssue(UUID issueId) {
		PaymentIssue issue = issues.findById(issueId).orElseThrow(() -> new ResourceNotFoundException(ISSUE_NOT_FOUND));
		if (issue.getStatus().isClosed()) {
			throw new ResourceConflictException(ALREADY_RESOLVED);
		}
		return issue;
	}

	private PaymentIssueDetailDto detail(IssueViewer viewer, UUID issueId) {
		PaymentIssueDto issue = issues.findVisible(viewer, issueId).orElseThrow(() -> new ResourceNotFoundException(ISSUE_NOT_FOUND));
		return new PaymentIssueDetailDto(issue, issues.findMessages(issueId));
	}

	private void notifyOthers(PaymentIssue issue, StatusActor actor, IssueSide actorSide, String title, String body) {
		Map<UUID, String> areas = new LinkedHashMap<>();
		issues.findRecipients(issue.getKind(), issue.getTargetId()).stream()
				.filter(recipient -> recipient.getSide() != actorSide)
				.filter(recipient -> recipient.getSide().isParty() || issue.isEscalated())
				.filter(recipient -> !recipient.getUserId().equals(actor.id()))
				.forEach(recipient -> areas.putIfAbsent(recipient.getUserId(), recipient.getArea()));
		String path = "/problems/" + issue.getKind().name() + "/" + issue.getTargetId();
		areas.forEach((userId, area) -> notifications.notify(userId, NotificationTopic.PAYMENTS, title, body, area + path));
	}

	private StatusActor actorOf(AuthenticatedUser principal) {
		return new StatusActor(principal.id(), issues.findUserName(principal.id()).orElse(principal.email()));
	}

	private static String preview(String text) {
		if (text.length() <= PREVIEW_LENGTH) {
			return text;
		}
		return text.substring(0, PREVIEW_LENGTH - 1) + "…";
	}

	private record Participation(IssueViewer viewer, PaymentIssueDto issue) {

		UUID issueId() {
			return issue.getIssueId();
		}

		IssueSide side() {
			return issue.getMe();
		}

	}

}
