package com.br.backend.viamedia.campaign.entity;

import com.br.backend.viamedia.commons.entity.CreatedEntity;
import com.br.backend.viamedia.commons.validation.DomainGuard;
import com.br.backend.viamedia.commons.vo.Sha256Digest;
import jakarta.persistence.AttributeOverride;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Immutable;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.UUID;

/**
 * Versão imutável dos termos de uma campanha, em JSON, com o hash SHA-256 que prova exatamente o que
 * cada participante aceitou.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Getter
@Entity
@Immutable
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "campaign_contract", uniqueConstraints = @UniqueConstraint(name = "uq_campaign_contract_version", columnNames = { "campaign_id", "contract_version" }))
public class CampaignContract extends CreatedEntity {

	@Column(name = "campaign_id", nullable = false)
	private UUID campaignId;

	@Column(name = "contract_version", nullable = false)
	private int contractVersion;

	@JdbcTypeCode(SqlTypes.JSON)
	@Column(name = "terms", nullable = false, columnDefinition = "jsonb")
	private String terms;

	@Embedded
	@AttributeOverride(name = "value", column = @Column(name = "sha256", nullable = false, length = 64))
	private Sha256Digest sha256;

	public CampaignContract(UUID campaignId, int contractVersion, String terms, Sha256Digest sha256) {
		this.campaignId = DomainGuard.notNull(campaignId, "A campanha");
		this.contractVersion = DomainGuard.positive(contractVersion, "A versão do contrato");
		this.terms = DomainGuard.notBlank(terms, "Os termos");
		this.sha256 = DomainGuard.notNull(sha256, "O hash dos termos");
	}

}
