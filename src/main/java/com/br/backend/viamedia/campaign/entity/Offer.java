package com.br.backend.viamedia.campaign.entity;

import com.br.backend.viamedia.campaign.enums.OfferStatus;
import com.br.backend.viamedia.campaign.vo.TermsAcceptance;
import com.br.backend.viamedia.commons.entity.AuditableEntity;
import com.br.backend.viamedia.commons.validation.DomainGuard;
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
 * Oferta de uma frota ou de um motorista independente para participar numa campanha: quantos veículos
 * disponibiliza e a aceitação eletrónica dos termos. Só pode existir uma oferta ativa por conta e
 * campanha.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Getter
@Entity
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(
		name = "offer",
		indexes = {
				@Index(name = "ux_offer_active", columnList = "campaign_id, organization_id", unique = true),
				@Index(name = "ix_offer_organization", columnList = "organization_id, status")
		})
public class Offer extends AuditableEntity {

	@Column(name = "campaign_id", nullable = false, updatable = false)
	private UUID campaignId;

	@Column(name = "organization_id", nullable = false, updatable = false)
	private UUID organizationId;

	@Column(name = "vehicles_offered", nullable = false)
	private int vehiclesOffered;

	@Enumerated(EnumType.STRING)
	@Column(name = "status", nullable = false, length = 20)
	private OfferStatus status = OfferStatus.PLEDGED;

	@Embedded
	private TermsAcceptance acceptance;

	public Offer(UUID campaignId, UUID organizationId, int vehiclesOffered) {
		this.campaignId = DomainGuard.notNull(campaignId, "A campanha");
		this.organizationId = DomainGuard.notNull(organizationId, "A conta");
		this.vehiclesOffered = DomainGuard.positive(vehiclesOffered, "Os veículos oferecidos");
	}

	public void acceptTerms(TermsAcceptance acceptance) {
		this.status = status.transitionTo(OfferStatus.ACCEPTED);
		this.acceptance = DomainGuard.notNull(acceptance, "A aceitação dos termos");
	}

	public void markVehiclesAssigned() {
		this.status = status.transitionTo(OfferStatus.VEHICLES_ASSIGNED);
	}

	public void withdraw() {
		this.status = status.transitionTo(OfferStatus.WITHDRAWN);
	}

	public void expire() {
		this.status = status.transitionTo(OfferStatus.EXPIRED);
	}

	public boolean isActive() {
		return !status.isTerminal();
	}

}
