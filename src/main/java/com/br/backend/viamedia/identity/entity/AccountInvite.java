package com.br.backend.viamedia.identity.entity;

import com.br.backend.viamedia.commons.entity.AuditableEntity;
import com.br.backend.viamedia.commons.validation.DomainGuard;
import com.br.backend.viamedia.commons.vo.EmailAddress;
import com.br.backend.viamedia.commons.vo.PhoneNumber;
import com.br.backend.viamedia.commons.vo.Sha256Digest;
import com.br.backend.viamedia.commons.vo.TaxNumber;
import com.br.backend.viamedia.identity.enums.AccountInviteKind;
import com.br.backend.viamedia.identity.enums.AccountInviteStatus;
import com.br.backend.viamedia.identity.enums.UserRole;
import jakarta.persistence.AttributeOverride;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Convite para criar uma conta na plataforma (membro da equipa, empresa de publicidade, marca direta,
 * frota ou instalador). Só o hash SHA-256 do token do link é guardado; o convite expira e só pode ser
 * aceite uma vez.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Getter
@Entity
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(
		name = "account_invite",
		indexes = {
				@Index(name = "ux_account_invite_pending", columnList = "email, kind", unique = true),
				@Index(name = "ix_account_invite_status", columnList = "status, created_at DESC"),
				@Index(name = "ix_account_invite_expiry", columnList = "expires_at")
		})
public class AccountInvite extends AuditableEntity {

	@Enumerated(EnumType.STRING)
	@Column(name = "kind", nullable = false, updatable = false, length = 15)
	private AccountInviteKind kind;

	@Getter(AccessLevel.NONE)
	@ElementCollection(fetch = FetchType.EAGER)
	@CollectionTable(name = "account_invite_role", joinColumns = @JoinColumn(name = "invite_id", nullable = false))
	@Enumerated(EnumType.STRING)
	@Column(name = "role", nullable = false, length = 30)
	private Set<UserRole> roles = new HashSet<>();

	@Column(name = "team_role_id")
	private UUID teamRoleId;

	@JdbcTypeCode(SqlTypes.JSON)
	@Column(name = "permissions", columnDefinition = "jsonb")
	private String permissions;

	@Column(name = "company_name", length = 200)
	private String companyName;

	@Embedded
	@AttributeOverride(name = "value", column = @Column(name = "nif", length = 9))
	private TaxNumber taxNumber;

	@Column(name = "name", nullable = false, length = 150)
	private String name;

	@Embedded
	@AttributeOverride(name = "value", column = @Column(name = "email", nullable = false, length = 254))
	private EmailAddress email;

	@Embedded
	@AttributeOverride(name = "value", column = @Column(name = "phone", length = 20))
	private PhoneNumber phone;

	@Column(name = "agency_org_id")
	private UUID agencyOrgId;

	@Embedded
	@AttributeOverride(name = "value", column = @Column(name = "token_hash", nullable = false, unique = true, length = 64))
	private Sha256Digest tokenHash;

	@Column(name = "expires_at", nullable = false)
	private Instant expiresAt;

	@Enumerated(EnumType.STRING)
	@Column(name = "status", nullable = false, length = 10)
	private AccountInviteStatus status = AccountInviteStatus.PENDING;

	@Column(name = "created_by", nullable = false, updatable = false)
	private UUID createdBy;

	@Column(name = "accepted_at")
	private Instant acceptedAt;

	@Column(name = "accepted_user_id")
	private UUID acceptedUserId;

	public AccountInvite(AccountInviteKind kind, String name, EmailAddress email, Set<UserRole> roles, Sha256Digest tokenHash, Instant expiresAt, UUID createdBy) {
		this.kind = DomainGuard.notNull(kind, "O tipo de convite");
		this.name = DomainGuard.maxLength(name, 150, "O nome");
		this.email = DomainGuard.notNull(email, "O e-mail");
		this.roles.addAll(DomainGuard.notNull(roles, "Os níveis de acesso"));
		this.tokenHash = DomainGuard.notNull(tokenHash, "O token");
		this.expiresAt = DomainGuard.notNull(expiresAt, "A validade");
		this.createdBy = DomainGuard.notNull(createdBy, "Quem convida");
	}

	public void describeCompany(String companyName, TaxNumber taxNumber, PhoneNumber phone, UUID agencyOrgId) {
		this.companyName = DomainGuard.optionalMaxLength(companyName, 200, "O nome da empresa");
		this.taxNumber = taxNumber;
		this.phone = phone;
		this.agencyOrgId = agencyOrgId;
	}

	public void grantTeamAccess(UUID teamRoleId, String permissions) {
		DomainGuard.require(kind == AccountInviteKind.TEAM, "Só convites de equipa têm cargo.");
		this.teamRoleId = DomainGuard.notNull(teamRoleId, "O cargo");
		this.permissions = permissions;
	}

	public void accept(UUID userId) {
		DomainGuard.require(!isExpired(), "O convite expirou.");
		this.status = status.transitionTo(AccountInviteStatus.ACCEPTED);
		this.acceptedUserId = DomainGuard.notNull(userId, "A pessoa");
		this.acceptedAt = Instant.now().truncatedTo(ChronoUnit.MICROS);
	}

	public void cancel() {
		this.status = status.transitionTo(AccountInviteStatus.CANCELLED);
	}

	public void expire() {
		this.status = status.transitionTo(AccountInviteStatus.EXPIRED);
	}

	public boolean isExpired() {
		return Instant.now().isAfter(expiresAt);
	}

	public Set<UserRole> roles() {
		return Set.copyOf(roles);
	}

}
