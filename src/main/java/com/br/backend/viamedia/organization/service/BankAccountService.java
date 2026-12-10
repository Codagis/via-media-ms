package com.br.backend.viamedia.organization.service;

import com.br.backend.viamedia.commons.exception.ResourceConflictException;
import com.br.backend.viamedia.commons.vo.FileReference;
import com.br.backend.viamedia.commons.vo.Iban;
import com.br.backend.viamedia.organization.entity.IbanRequest;
import com.br.backend.viamedia.organization.repository.IbanRequestRepository;
import com.br.backend.viamedia.storage.service.FileConfirmationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.UUID;

/**
 * IBAN de uma conta por validar (US-02.06): o IBAN indicado no cadastro fica num pedido pendente, à espera do
 * comprovativo bancário enviado depois de entrar (um ficheiro já enviado pela própria pessoa, confirmado fora da
 * transação). Só depois de validado pela Via Media passa a ser o IBAN da conta.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 10/12/2026
 */
@Service
@RequiredArgsConstructor
public class BankAccountService {

	private final IbanRequestRepository requests;

	private final FileConfirmationService files;

	private final TransactionTemplate transactions;

	@Transactional(propagation = Propagation.MANDATORY)
	public void requestOnSignup(UUID organizationId, Iban iban, UUID requestedBy) {
		requests.save(IbanRequest.awaitingProof(organizationId, iban, requestedBy));
	}

	public void submitProof(UUID organizationId, UUID uploaderId, UUID fileId) {
		UUID requestId = requests.findIdAwaitingProof(organizationId).orElseThrow(BankAccountService::nothingAwaitingProof);
		FileReference proof = files.readyReference(fileId, uploaderId);
		transactions.executeWithoutResult(status -> {
			IbanRequest request = requests.findById(requestId).filter(IbanRequest::isAwaitingProof).orElseThrow(BankAccountService::nothingAwaitingProof);
			request.attachProof(proof);
			requests.saveAndFlush(request);
		});
	}

	private static ResourceConflictException nothingAwaitingProof() {
		return new ResourceConflictException("Não há nenhum IBAN à espera do comprovativo.");
	}

}
