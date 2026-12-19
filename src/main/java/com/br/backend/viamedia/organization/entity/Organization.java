package com.br.backend.viamedia.organization.entity;

import com.br.backend.viamedia.commons.entity.AuditableEntity;
import com.br.backend.viamedia.commons.validation.DomainGuard;
import com.br.backend.viamedia.commons.vo.ContactPerson;
import com.br.backend.viamedia.commons.vo.EmailAddress;
import com.br.backend.viamedia.commons.vo.FileReference;
import com.br.backend.viamedia.commons.vo.Iban;
import com.br.backend.viamedia.commons.vo.PostalAddress;
import com.br.backend.viamedia.commons.vo.TaxNumber;
import com.br.backend.viamedia.organization.enums.OrganizationType;
import com.br.backend.viamedia.organization.enums.PaymentModel;
import com.br.backend.viamedia.organization.enums.ServicePackage;
import com.br.backend.viamedia.organization.enums.VatRegime;
import com.br.backend.viamedia.organization.vo.AccountReview;
import com.br.backend.viamedia.organization.vo.InstallDefaults;
import com.br.backend.viamedia.organization.vo.Reputation;
import com.br.backend.viamedia.organization.vo.WhiteLabel;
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

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Conta de uma organização na plataforma: a própria Via Media, empresas de publicidade, anunciantes,
 * frotas TVDE, motoristas independentes e empresas instaladoras. Reúne a identificação fiscal, a
 * validação pela Via Media, os dados de pagamento, a reputação, o plano contratado e a marca própria.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Getter
@Entity
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(
		name = "organization",
		indexes = {
				@Index(name = "ux_organization_type_nif", columnList = "type, nif", unique = true),
				@Index(name = "ux_organization_advertiser_nif", columnList = "agency_org_id, nif", unique = true),
				@Index(name = "ix_organization_type_approval", columnList = "type, approval"),
				@Index(name = "ix_organization_pending", columnList = "created_at"),
				@Index(name = "ix_organization_agency", columnList = "agency_org_id"),
				@Index(name = "ix_organization_plan", columnList = "plan_id"),
				@Index(name = "ix_organization_name_lower", columnList = "name")
		})
public class Organization extends AuditableEntity {

	@Enumerated(EnumType.STRING)
	@Column(name = "type", nullable = false, updatable = false, length = 20)
	private OrganizationType type;

	@Column(name = "name", nullable = false, length = 200)
	private String name;

	@Embedded
	@AttributeOverride(name = "value", column = @Column(name = "nif", nullable = false, length = 9))
	private TaxNumber taxNumber;

	@Embedded
	@AttributeOverride(name = "value", column = @Column(name = "email", nullable = false, length = 254))
	private EmailAddress email;

	@Embedded
	private PostalAddress address;

	@Embedded
	@AttributeOverride(name = "name", column = @Column(name = "manager_name", length = 150))
	@AttributeOverride(name = "email.value", column = @Column(name = "manager_email", length = 254))
	@AttributeOverride(name = "phone.value", column = @Column(name = "manager_phone", length = 20))
	private ContactPerson manager;

	@Embedded
	private AccountReview review = AccountReview.pending();

	@Embedded
	@AttributeOverride(name = "value", column = @Column(name = "iban", length = 34))
	private Iban iban;

	@Embedded
	@AttributeOverride(name = "fileId", column = @Column(name = "iban_proof_file_id"))
	@AttributeOverride(name = "url", column = @Column(name = "iban_proof_url", length = FileReference.MAXIMUM_URL_LENGTH))
	private FileReference ibanProof;

	@Enumerated(EnumType.STRING)
	@Column(name = "payment_model", length = 10)
	private PaymentModel paymentModel;

	@Enumerated(EnumType.STRING)
	@Column(name = "vat_regime", length = 10)
	private VatRegime vatRegime;

	@Column(name = "payout_tracking", nullable = false)
	private boolean payoutTracking;

	@Embedded
	private Reputation reputation;

	@Embedded
	private InstallDefaults installDefaults;

	@Embedded
	private WhiteLabel whiteLabel;

	@Column(name = "direct_brand", nullable = false)
	private boolean directBrand;

	@Column(name = "agency_org_id", updatable = false)
	private UUID agencyOrgId;

	@Embedded
	@AttributeOverride(name = "fileId", column = @Column(name = "logo_file_id"))
	@AttributeOverride(name = "url", column = @Column(name = "logo_url", length = FileReference.MAXIMUM_URL_LENGTH))
	private FileReference logo;

	@Column(name = "plan_id")
	private UUID planId;

	@Enumerated(EnumType.STRING)
	@Column(name = "service_package", length = 15)
	private ServicePackage servicePackage;

	@Column(name = "payment_file_enabled", nullable = false)
	private boolean paymentFileEnabled;

	@Getter(AccessLevel.NONE)
	@ElementCollection(fetch = FetchType.LAZY)
	@CollectionTable(
			name = "organization_installer",
			joinColumns = @JoinColumn(name = "installer_org_id", nullable = false),
			indexes = @Index(name = "ix_organization_installer_agency", columnList = "agency_org_id"))
	@Column(name = "agency_org_id", nullable = false)
	private Set<UUID> servedAgencies = new HashSet<>();

	private Organization(OrganizationType type, String name, TaxNumber taxNumber, EmailAddress email) {
		this.type = DomainGuard.notNull(type, "O tipo de conta");
		rename(name);
		this.taxNumber = DomainGuard.notNull(taxNumber, "O NIF");
		this.email = DomainGuard.notNull(email, "O e-mail");
	}

	public static Organization register(OrganizationType type, String name, TaxNumber taxNumber, EmailAddress email) {
		DomainGuard.require(type != OrganizationType.ADVERTISER, "Um anunciante é registado por uma empresa de publicidade.");
		Organization organization = new Organization(type, name, taxNumber, email);
		organization.reputation = Reputation.INITIAL;
		return organization;
	}

	public static Organization registerPlatform(String name, TaxNumber taxNumber, EmailAddress email) {
		Organization platform = new Organization(OrganizationType.PLATFORM, name, taxNumber, email);
		platform.review = AccountReview.preApproved();
		return platform;
	}

	public static Organization registerAdvertiser(UUID agencyOrgId, String name, TaxNumber taxNumber, EmailAddress email) {
		Organization advertiser = new Organization(OrganizationType.ADVERTISER, name, taxNumber, email);
		advertiser.agencyOrgId = DomainGuard.notNull(agencyOrgId, "A empresa de publicidade");
		return advertiser;
	}

	public boolean isClientOf(UUID agencyOrgId) {
		return type == OrganizationType.ADVERTISER && this.agencyOrgId.equals(agencyOrgId);
	}

	public void rename(String name) {
		this.name = DomainGuard.maxLength(name, 200, "O nome da conta");
	}

	public void changeContacts(EmailAddress email, PostalAddress address, ContactPerson manager) {
		this.email = DomainGuard.notNull(email, "O e-mail");
		this.address = address;
		this.manager = manager;
	}

	/**
	 * Conta do motorista independente encerrada: o nome, o e-mail e o gerente eram os da própria pessoa e deixam de
	 * existir. O NIF, o IBAN e os pagamentos ficam, porque são dados fiscais (10 anos).
	 */
	public void anonymize(String name, EmailAddress email) {
		DomainGuard.require(type == OrganizationType.INDEPENDENT, "Só a conta do motorista independente é anonimizada com a pessoa.");
		rename(name);
		changeContacts(email, null, null);
	}

	public void approve(UUID reviewer) {
		this.review = review.approve(reviewer);
	}

	public void reject(UUID reviewer, String reason) {
		this.review = review.reject(reviewer, reason);
	}

	public void resubmit() {
		this.review = review.resubmit();
	}

	public boolean isApproved() {
		return review.isApproved();
	}

	public void changeBankAccount(Iban iban, FileReference proof) {
		this.iban = DomainGuard.notNull(iban, "O IBAN");
		this.ibanProof = DomainGuard.notNull(proof, "O comprovativo do IBAN");
	}

	public void configurePayouts(PaymentModel paymentModel, VatRegime vatRegime, boolean payoutTracking) {
		this.paymentModel = paymentModel;
		this.vatRegime = vatRegime;
		this.payoutTracking = payoutTracking;
	}

	public void adjustReputation(short delta) {
		this.reputation = reputation.adjust(delta);
	}

	public void subscribe(UUID planId, ServicePackage servicePackage, boolean paymentFileEnabled) {
		requireAgency();
		this.planId = DomainGuard.notNull(planId, "O plano");
		this.servicePackage = DomainGuard.notNull(servicePackage, "O pacote de serviço");
		this.paymentFileEnabled = paymentFileEnabled;
	}

	public void configureInstallDefaults(InstallDefaults installDefaults) {
		requireAgency();
		this.installDefaults = installDefaults;
	}

	public void brand(WhiteLabel whiteLabel, FileReference logo) {
		this.whiteLabel = whiteLabel;
		this.logo = logo;
	}

	public void markAsDirectBrand() {
		requireAgency();
		this.directBrand = true;
	}

	public void serveAgency(UUID agencyOrgId) {
		DomainGuard.require(type == OrganizationType.INSTALLER_COMPANY, "Só empresas instaladoras servem agências.");
		servedAgencies.add(DomainGuard.notNull(agencyOrgId, "A empresa de publicidade"));
	}

	public void stopServingAgency(UUID agencyOrgId) {
		servedAgencies.remove(agencyOrgId);
	}

	public Set<UUID> servedAgencies() {
		return Collections.unmodifiableSet(servedAgencies);
	}

	private void requireAgency() {
		DomainGuard.require(type == OrganizationType.AGENCY, "Esta operação é exclusiva das empresas de publicidade.");
	}

	@PrePersist
	@PreUpdate
	private void verifyInvariants() {
		DomainGuard.require(type != OrganizationType.ADVERTISER || agencyOrgId != null, "Um anunciante pertence sempre a uma empresa de publicidade.");
	}

}
