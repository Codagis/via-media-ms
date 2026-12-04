package com.br.backend.viamedia.identity.entity;

import com.br.backend.viamedia.commons.entity.AuditableEntity;
import com.br.backend.viamedia.commons.validation.DomainGuard;
import com.br.backend.viamedia.identity.enums.SignupFunnelType;
import com.br.backend.viamedia.identity.enums.SignupStep;
import jakarta.persistence.Column;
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
 * Registo anónimo de uma tentativa de registo, usado no funil de conversão (onde as pessoas desistem
 * ou encontram erros). Não guarda dados pessoais.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Getter
@Entity
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "signup_track", indexes = @Index(name = "ix_signup_track_type_created", columnList = "type, created_at"))
public class SignupTrack extends AuditableEntity {

	@Enumerated(EnumType.STRING)
	@Column(name = "type", nullable = false, updatable = false, length = 15)
	private SignupFunnelType type;

	@Enumerated(EnumType.STRING)
	@Column(name = "last_step", nullable = false, length = 10)
	private SignupStep lastStep = SignupStep.STARTED;

	@Column(name = "error_group", length = 80)
	private String errorGroup;

	@Column(name = "organization_id")
	private UUID organizationId;

	public SignupTrack(SignupFunnelType type) {
		this.type = DomainGuard.notNull(type, "O tipo de registo");
	}

	public void fail(String errorGroup) {
		requireOpen();
		this.lastStep = SignupStep.ERROR;
		this.errorGroup = DomainGuard.maxLength(errorGroup, 80, "O grupo de erro");
	}

	public void complete(UUID organizationId) {
		requireOpen();
		this.lastStep = SignupStep.DONE;
		this.organizationId = DomainGuard.notNull(organizationId, "A organização criada");
	}

	private void requireOpen() {
		DomainGuard.require(lastStep != SignupStep.DONE, "O registo já foi concluído.");
	}

}
