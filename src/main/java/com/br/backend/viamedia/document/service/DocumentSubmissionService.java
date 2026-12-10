package com.br.backend.viamedia.document.service;

import com.br.backend.viamedia.commons.exception.InvalidFieldsException;
import com.br.backend.viamedia.commons.exception.ResourceNotFoundException;
import com.br.backend.viamedia.commons.vo.FileReference;
import com.br.backend.viamedia.document.dto.DocumentDto;
import com.br.backend.viamedia.document.dto.DocumentSubmissionRequest;
import com.br.backend.viamedia.document.dto.DocumentSubmittedEvent;
import com.br.backend.viamedia.document.entity.PlatformDocument;
import com.br.backend.viamedia.document.enums.DocumentKind;
import com.br.backend.viamedia.document.enums.DocumentOwnerType;
import com.br.backend.viamedia.document.repository.PlatformDocumentRepository;
import com.br.backend.viamedia.fleet.service.VehicleRegistrationService;
import com.br.backend.viamedia.identity.enums.UserRole;
import com.br.backend.viamedia.security.authentication.AuthenticatedUser;
import com.br.backend.viamedia.storage.service.FileConfirmationService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Envio de documentos depois de entrar (US-05.01): o motorista independente envia o seu Cartão de Cidadão, e o
 * independente ou a frota enviam o certificado de matrícula de um veículo da sua conta (o de outra conta responde
 * como inexistente). Frente e verso são obrigatórios e têm de ser ficheiros enviados pela própria pessoa, confirmados
 * fora da transação. O documento fica {@code UPLOADED}, à espera da validação.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 10/12/2026
 */
@Service
@RequiredArgsConstructor
public class DocumentSubmissionService {

	private static final String KIND_FIELD = "kind";

	private static final String VEHICLE_FIELD = "vehicleId";

	private static final String BACK_FIELD = "backFileId";

	private final PlatformDocumentRepository documents;

	private final VehicleRegistrationService vehicles;

	private final FileConfirmationService files;

	private final TransactionTemplate transactions;

	private final ApplicationEventPublisher events;

	public DocumentDto submit(DocumentSubmissionRequest request, AuthenticatedUser principal) {
		Owner owner = ownerOf(request, principal);
		if (request.frontFileId().equals(request.backFileId())) {
			throw new InvalidFieldsException(Map.of(BACK_FIELD, "A frente e o verso têm de ser ficheiros diferentes."));
		}
		FileReference front = files.readyReference(request.frontFileId(), principal.id());
		FileReference back = files.readyReference(request.backFileId(), principal.id());
		PlatformDocument document = transactions.execute(status -> documents.saveAndFlush(
				new PlatformDocument(owner.type(), owner.id(), principal.organizationId(), request.kind(), front, back)));
		events.publishEvent(new DocumentSubmittedEvent(document.getId(), principal.organizationId(), document.getKind()));
		return new DocumentDto(document.getId(), document.getKind(), document.getOwnerType(), document.getOwnerId(), document.getStatus());
	}

	private Owner ownerOf(DocumentSubmissionRequest request, AuthenticatedUser principal) {
		DocumentKind kind = request.kind();
		if (kind == DocumentKind.CITIZEN_CARD && principal.roles().contains(UserRole.INDEPENDENT_DRIVER)) {
			return new Owner(DocumentOwnerType.USER, principal.id());
		}
		if (kind == DocumentKind.CITIZEN_CARD) {
			throw new InvalidFieldsException(Map.of(KIND_FIELD, "O Cartão de Cidadão é enviado pelo próprio motorista independente."));
		}
		if (kind != DocumentKind.VEHICLE_REGISTRATION) {
			throw new InvalidFieldsException(Map.of(KIND_FIELD, "Este documento não é enviado por aqui."));
		}
		UUID vehicleId = Optional.ofNullable(request.vehicleId())
				.orElseThrow(() -> new InvalidFieldsException(Map.of(VEHICLE_FIELD, "Indique o veículo do certificado de matrícula.")));
		if (!vehicles.isOwnedBy(vehicleId, principal.organizationId())) {
			throw new ResourceNotFoundException("Veículo não encontrado.");
		}
		return new Owner(DocumentOwnerType.VEHICLE, vehicleId);
	}

	private record Owner(DocumentOwnerType type, UUID id) {
	}

}
