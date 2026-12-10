package com.br.backend.viamedia.organization.entity;

import com.br.backend.viamedia.commons.entity.AuditableEntity;
import com.br.backend.viamedia.commons.validation.DomainGuard;
import com.br.backend.viamedia.commons.vo.ActorStamp;
import com.br.backend.viamedia.commons.vo.FileReference;
import com.br.backend.viamedia.commons.vo.Iban;
import com.br.backend.viamedia.organization.enums.IbanRequestStatus;
import jakarta.persistence.AttributeOverride;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.UUID;

/**
 * Pedido de alteração do IBAN de uma conta, acompanhado do comprovativo bancário guardado na nuvem.
 * O novo IBAN só entra em vigor depois de aprovado pela Via Media; só pode existir um pedido pendente
 * por conta. No cadastro do motorista independente, o IBAN chega antes de haver sessão: o pedido fica à espera do
 * comprovativo, enviado depois de entrar, e só pode ser aprovado com ele.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Getter
@Entity
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(
		name = "iban_request",
		indexes = {
				@Index(name = "ux_iban_request_pending", columnList = "organization_id", unique = true),
				@Index(name = "ix_iban_request_status", columnList = "status, created_at")
		})
public class IbanRequest extends AuditableEntity {

	@Column(name = "organization_id", nullable = false, updatable = false)
	private UUID organizationId;

	@Embedded
	@AttributeOverride(name = "value", column = @Column(name = "iban", nullable = false, updatable = false, length = 34))
	private Iban iban;

	@Embedded
	@AttributeOverride(name = "fileId", column = @Column(name = "proof_file_id"))
	@AttributeOverride(name = "url", column = @Column(name = "proof_url", length = FileReference.MAXIMUM_URL_LENGTH))
	private FileReference proof;

	@Enumerated(EnumType.STRING)
	@Column(name = "status", nullable = false, length = 10)
	private IbanRequestStatus status = IbanRequestStatus.PENDING;

	@Column(name = "note", length = 500)
	private String note;

	@Column(name = "requested_by", updatable = false)
	private UUID requestedBy;

	@Embedded
	@AttributeOverride(name = "actorId", column = @Column(name = "decided_by"))
	@AttributeOverride(name = "occurredAt", column = @Column(name = "decided_at"))
	private ActorStamp decision;

	public IbanRequest(UUID organizationId, Iban iban, FileReference proof, UUID requestedBy) {
		this.organizationId = DomainGuard.notNull(organizationId, "A conta");
		this.iban = DomainGuard.notNull(iban, "O IBAN");
		this.proof = DomainGuard.notNull(proof, "O comprovativo do IBAN");
		this.requestedBy = requestedBy;
	}

	private IbanRequest(UUID organizationId, Iban iban, UUID requestedBy) {
		this.organizationId = DomainGuard.notNull(organizationId, "A conta");
		this.iban = DomainGuard.notNull(iban, "O IBAN");
		this.requestedBy = requestedBy;
	}

	public static IbanRequest awaitingProof(UUID organizationId, Iban iban, UUID requestedBy) {
		return new IbanRequest(organizationId, iban, requestedBy);
	}

	public boolean isAwaitingProof() {
		return status == IbanRequestStatus.PENDING && proof == null;
	}

	public void attachProof(FileReference proof) {
		DomainGuard.require(isAwaitingProof(), "Este pedido de IBAN já tem comprovativo.");
		this.proof = DomainGuard.notNull(proof, "O comprovativo do IBAN");
	}

	public void approve(Organization organization, UUID reviewer) {
		DomainGuard.require(organization.getId().equals(organizationId), "O pedido não pertence a esta conta.");
		DomainGuard.require(proof != null, "O IBAN só pode ser validado com o comprovativo bancário.");
		decide(IbanRequestStatus.APPROVED, reviewer, null);
		organization.changeBankAccount(iban, proof);
	}

	public void reject(UUID reviewer, String reason) {
		decide(IbanRequestStatus.REJECTED, reviewer, DomainGuard.maxLength(reason, 500, "O motivo da recusa"));
	}

	private void decide(IbanRequestStatus outcome, UUID reviewer, String reason) {
		this.status = status.transitionTo(outcome);
		this.note = reason;
		this.decision = ActorStamp.now(reviewer);
	}

}
