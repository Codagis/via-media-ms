package com.br.backend.viamedia.organization.service;

import com.br.backend.viamedia.commons.exception.DomainRuleViolationException;
import com.br.backend.viamedia.commons.exception.InvalidFieldsException;
import com.br.backend.viamedia.commons.exception.ResourceConflictException;
import com.br.backend.viamedia.commons.exception.ResourceNotFoundException;
import com.br.backend.viamedia.commons.vo.FileReference;
import com.br.backend.viamedia.commons.vo.Iban;
import com.br.backend.viamedia.organization.dto.IbanChangeRequest;
import com.br.backend.viamedia.organization.dto.IbanRequestDto;
import com.br.backend.viamedia.organization.entity.IbanRequest;
import com.br.backend.viamedia.organization.entity.Organization;
import com.br.backend.viamedia.organization.repository.IbanRequestRepository;
import com.br.backend.viamedia.organization.repository.OrganizationRepository;
import com.br.backend.viamedia.storage.service.FileConfirmationService;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * IBAN de uma conta por validar (US-02.06): o IBAN indicado no cadastro fica num pedido pendente, à espera do
 * comprovativo bancário enviado depois de entrar (um ficheiro já enviado pela própria pessoa, confirmado fora da
 * transação). Só depois de validado pela Via Media passa a ser o IBAN da conta. A frota pede um IBAN novo já com o
 * comprovativo (T-01.05): o IBAN com dígito de controlo errado é recusado na hora, só pode haver um pedido por
 * decidir e, até ser validado, os pagamentos continuam a usar o IBAN validado atual.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 10/12/2026
 */
@Service
@RequiredArgsConstructor
public class BankAccountService {

	private static final String IBAN_FIELD = "iban";

	private final IbanRequestRepository requests;

	private final OrganizationRepository organizations;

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

	public IbanRequestDto requestChange(UUID organizationId, UUID requesterId, IbanChangeRequest change) {
		Iban iban = parsed(change.iban()).orElseThrow(() -> new InvalidFieldsException(Map.of(IBAN_FIELD, "IBAN inválido: confira as letras e os algarismos.")));
		Organization organization = organizations.findById(organizationId).orElseThrow(() -> new ResourceNotFoundException("Conta não encontrada."));
		if (iban.equals(organization.getIban())) {
			throw new InvalidFieldsException(Map.of(IBAN_FIELD, "Este IBAN já é o IBAN validado da conta."));
		}
		if (requests.existsPending(organizationId)) {
			throw alreadyPending();
		}
		FileReference proof = files.readyReference(change.proofFileId(), requesterId);
		try {
			transactions.executeWithoutResult(status -> requests.saveAndFlush(new IbanRequest(organizationId, iban, proof, requesterId)));
		}
		catch (DataIntegrityViolationException exception) {
			throw alreadyPending();
		}
		return requests.findLatest(organizationId).orElseThrow();
	}

	private static Optional<Iban> parsed(String value) {
		try {
			return Optional.of(Iban.of(value));
		}
		catch (DomainRuleViolationException exception) {
			return Optional.empty();
		}
	}

	private static ResourceConflictException alreadyPending() {
		return new ResourceConflictException("Já há um pedido de alteração do IBAN por validar. Aguarde a decisão da Via Media.");
	}

	private static ResourceConflictException nothingAwaitingProof() {
		return new ResourceConflictException("Não há nenhum IBAN à espera do comprovativo.");
	}

}
