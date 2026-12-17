package com.br.backend.viamedia.payment.service;

import com.br.backend.viamedia.payment.dto.IssueViewer;
import com.br.backend.viamedia.payment.repository.PaymentIssueRepository;
import com.br.backend.viamedia.security.authentication.AuthenticatedUser;
import com.br.backend.viamedia.storage.service.SharedFileAccess;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * Partilha dos anexos dos problemas com pagamentos (T-01.03): quem pode ver o problema lê os ficheiros anexados às
 * mensagens dessa conversa, também depois de resolvido. Os outros ficheiros das partes continuam só de quem os enviou.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 17/12/2026
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PaymentIssueFileAccess implements SharedFileAccess {

	private final PaymentIssueRepository issues;

	@Override
	public boolean isSharedWith(UUID fileId, AuthenticatedUser reader) {
		return issues.existsVisibleAttachment(IssueViewer.of(reader), fileId);
	}

}
