package com.br.backend.viamedia.identity.entity;

import com.br.backend.viamedia.commons.entity.AuditableEntity;
import com.br.backend.viamedia.commons.validation.DomainGuard;
import com.br.backend.viamedia.commons.vo.EmailAddress;
import com.br.backend.viamedia.commons.vo.PhoneNumber;
import com.br.backend.viamedia.commons.vo.TaxNumber;
import com.br.backend.viamedia.identity.enums.UserRole;
import com.br.backend.viamedia.identity.enums.UserStatus;
import com.br.backend.viamedia.identity.vo.OwnCarPayout;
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
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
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
 * Pessoa com acesso à plataforma, sempre ligada a uma organização. Guarda os dados de contacto, os
 * níveis de acesso, o estado da conta (ativa, suspensa, bloqueada ou encerrada), a ligação ao fornecedor de
 * identidade, as preferências de notificação e, conforme o perfil, o cargo na equipa da Via Media ou o
 * pagamento de carro próprio. Ao encerrar a conta, os dados pessoais são anonimizados e o NIF fica (dado fiscal).
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Getter
@Entity
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(
		name = "\"user\"",
		indexes = {
				@Index(name = "ux_user_email", columnList = "email", unique = true),
				@Index(name = "ix_user_organization", columnList = "organization_id"),
				@Index(name = "ix_user_team_role", columnList = "team_role_id"),
				@Index(name = "ix_user_iban_pending", columnList = "updated_at"),
				@Index(name = "ix_user_status", columnList = "status, created_at DESC")
		})
public class User extends AuditableEntity {

	public static final String CLOSED_NAME = "Conta encerrada";

	@Column(name = "organization_id", nullable = false)
	private UUID organizationId;

	@Column(name = "external_subject", unique = true, length = 255)
	private String externalSubject;

	@Column(name = "name", nullable = false, length = 150)
	private String name;

	@Embedded
	@AttributeOverride(name = "value", column = @Column(name = "email", nullable = false, length = 254))
	private EmailAddress email;

	@Embedded
	@AttributeOverride(name = "value", column = @Column(name = "phone", length = 20))
	private PhoneNumber phone;

	@Embedded
	@AttributeOverride(name = "value", column = @Column(name = "nif", length = 9))
	private TaxNumber taxNumber;

	@Enumerated(EnumType.STRING)
	@Column(name = "status", nullable = false, length = 10)
	private UserStatus status = UserStatus.ACTIVE;

	@Column(name = "status_reason", length = 500)
	private String statusReason;

	@Column(name = "last_login_at")
	private Instant lastLoginAt;

	@Column(name = "mfa_enabled", nullable = false)
	private boolean mfaEnabled;

	@Column(name = "mfa_changed_at")
	private Instant mfaChangedAt;

	@Column(name = "notify_new_campaigns", nullable = false)
	private boolean notifyNewCampaigns = true;

	@Column(name = "notify_marketing", nullable = false)
	private boolean notifyMarketing = true;

	@Column(name = "closed_at")
	private Instant closedAt;

	@Getter(AccessLevel.NONE)
	@ElementCollection(fetch = FetchType.EAGER)
	@CollectionTable(
			name = "user_role",
			joinColumns = @JoinColumn(name = "user_id", nullable = false),
			indexes = @Index(name = "ix_user_role_role", columnList = "role"))
	@Enumerated(EnumType.STRING)
	@Column(name = "role", nullable = false, length = 30)
	private Set<UserRole> roles = new HashSet<>();

	@Column(name = "own_car", nullable = false)
	private boolean ownCar;

	@Embedded
	private OwnCarPayout ownCarPayout;

	@Column(name = "team_role_id")
	private UUID teamRoleId;

	@JdbcTypeCode(SqlTypes.JSON)
	@Column(name = "permissions", columnDefinition = "jsonb")
	private String permissions;

	public User(UUID organizationId, String name, EmailAddress email, Set<UserRole> roles) {
		this.organizationId = DomainGuard.notNull(organizationId, "A organização");
		this.email = DomainGuard.notNull(email, "O e-mail");
		DomainGuard.require(roles != null && !roles.isEmpty(), "A pessoa precisa de pelo menos um nível de acesso.");
		this.roles.addAll(roles);
		changeProfile(name, null, null);
	}

	public void changeProfile(String name, PhoneNumber phone, TaxNumber taxNumber) {
		this.name = DomainGuard.maxLength(name, 150, "O nome");
		this.phone = phone;
		this.taxNumber = taxNumber;
	}

	public void changeContact(String name, PhoneNumber phone) {
		this.name = DomainGuard.maxLength(DomainGuard.notBlank(name, "O nome").strip(), 150, "O nome");
		this.phone = DomainGuard.notNull(phone, "O telefone");
	}

	public void changeEmail(EmailAddress email) {
		this.email = DomainGuard.notNull(email, "O e-mail");
	}

	public void changeNotificationPreferences(boolean newCampaigns, boolean marketing) {
		this.notifyNewCampaigns = newCampaigns;
		this.notifyMarketing = marketing;
	}

	/**
	 * Encerra a conta a pedido da própria pessoa: deixa de ter acesso, perde a ligação ao Keycloak e fica sem os
	 * dados pessoais (nome, e-mail, telefone, IBAN do carro próprio). O NIF fica, porque é um dado fiscal.
	 */
	public void close() {
		DomainGuard.require(!isPlatformStaff(), "A conta da equipa da Via Media é encerrada pela administração.");
		this.status = status.transitionTo(UserStatus.CLOSED);
		this.statusReason = null;
		this.closedAt = Instant.now().truncatedTo(ChronoUnit.MICROS);
		this.name = CLOSED_NAME;
		this.email = EmailAddress.of("encerrada-" + getId() + "@conta-encerrada.invalid");
		this.phone = null;
		this.externalSubject = null;
		this.mfaEnabled = false;
		this.notifyNewCampaigns = false;
		this.notifyMarketing = false;
		stopUsingOwnCar();
	}

	public void linkIdentity(String externalSubject) {
		DomainGuard.require(this.externalSubject == null, "A pessoa já está ligada a uma identidade.");
		this.externalSubject = DomainGuard.maxLength(externalSubject, 255, "O identificador externo");
	}

	public void recordLogin() {
		DomainGuard.require(status.isSignInAllowed(), "A conta está suspensa.");
		this.lastLoginAt = Instant.now().truncatedTo(ChronoUnit.MICROS);
	}

	public void grant(UserRole role) {
		roles.add(DomainGuard.notNull(role, "O nível de acesso"));
	}

	public void revoke(UserRole role) {
		DomainGuard.require(roles.size() > 1, "A pessoa precisa de pelo menos um nível de acesso.");
		roles.remove(role);
	}

	public boolean isPlatformStaff() {
		return roles.stream().anyMatch(UserRole::isPlatformStaff);
	}

	public boolean requiresMfa() {
		return mfaEnabled || isPlatformStaff();
	}

	public void enableMfa() {
		this.mfaEnabled = true;
		this.mfaChangedAt = Instant.now().truncatedTo(ChronoUnit.MICROS);
	}

	/** A equipa da Via Media tem o segundo fator sempre ligado: não o pode desligar. */
	public void requireOptionalMfa() {
		DomainGuard.require(!isPlatformStaff(), "O segundo fator é obrigatório para a equipa da Via Media.");
	}

	public void disableMfa() {
		requireOptionalMfa();
		this.mfaEnabled = false;
		this.mfaChangedAt = Instant.now().truncatedTo(ChronoUnit.MICROS);
	}

	public boolean hasRole(UserRole role) {
		return roles.contains(role);
	}

	public Set<UserRole> roles() {
		return Set.copyOf(roles);
	}

	public void suspend(String reason) {
		changeStatus(UserStatus.SUSPENDED, reason);
	}

	public void block(String reason) {
		changeStatus(UserStatus.BLOCKED, reason);
	}

	public void reactivate() {
		this.status = status.transitionTo(UserStatus.ACTIVE);
		this.statusReason = null;
	}

	public void joinTeam(UUID teamRoleId, String permissions) {
		this.teamRoleId = DomainGuard.notNull(teamRoleId, "O cargo");
		this.permissions = permissions;
	}

	public void useOwnCar(OwnCarPayout payout) {
		this.ownCar = true;
		this.ownCarPayout = DomainGuard.notNull(payout, "O pagamento do carro próprio");
	}

	public void stopUsingOwnCar() {
		this.ownCar = false;
		this.ownCarPayout = null;
	}

	public void validateOwnCarIban() {
		this.ownCarPayout = requireOwnCarPayout().validate();
	}

	public void rejectOwnCarIban(String reason) {
		this.ownCarPayout = requireOwnCarPayout().reject(reason);
	}

	private OwnCarPayout requireOwnCarPayout() {
		return DomainGuard.notNull(ownCarPayout, "O pagamento do carro próprio");
	}

	private void changeStatus(UserStatus target, String reason) {
		this.status = status.transitionTo(target);
		this.statusReason = DomainGuard.maxLength(reason, 500, "O motivo");
	}

	@PrePersist
	@PreUpdate
	private void verifyInvariants() {
		DomainGuard.require(!ownCar || ownCarPayout != null, "Um motorista com carro próprio precisa do valor mensal e do IBAN.");
	}

}
