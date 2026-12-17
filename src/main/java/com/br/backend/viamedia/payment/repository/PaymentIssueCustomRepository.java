package com.br.backend.viamedia.payment.repository;

import com.br.backend.viamedia.payment.dto.IssueRecipientDto;
import com.br.backend.viamedia.payment.dto.IssueViewer;
import com.br.backend.viamedia.payment.dto.PaymentIssueDto;
import com.br.backend.viamedia.payment.dto.PaymentIssueFilter;
import com.br.backend.viamedia.payment.dto.PaymentIssueMessageDto;
import com.br.backend.viamedia.payment.dto.PaymentTargetDto;
import com.br.backend.viamedia.payment.enums.IssueKind;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Consultas dos problemas de pagamento: a lista do que a pessoa pode ver (é parte do pagamento ou, no Financeiro e na
 * Administração da Via Media, o problema foi escalado ou a Via Media é parte), um problema, as mensagens, se um ficheiro
 * é anexo de um problema que a pessoa pode ver, o pagamento sobre o qual se abre um problema, as pessoas a avisar e o
 * nome de quem escreve.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 11/12/2026
 */
public interface PaymentIssueCustomRepository {

	Page<PaymentIssueDto> findVisible(IssueViewer viewer, PaymentIssueFilter filter, Pageable pageable);

	Optional<PaymentIssueDto> findVisible(IssueViewer viewer, UUID issueId);

	List<PaymentIssueMessageDto> findMessages(UUID issueId);

	boolean existsVisibleAttachment(IssueViewer viewer, UUID fileId);

	Optional<PaymentTargetDto> findTarget(IssueViewer viewer, IssueKind kind, UUID targetId);

	List<IssueRecipientDto> findRecipients(IssueKind kind, UUID targetId);

	Optional<String> findUserName(UUID userId);

}
