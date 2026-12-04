package com.br.backend.viamedia.campaign.entity;

import com.br.backend.viamedia.campaign.enums.ZoneScope;
import com.br.backend.viamedia.commons.entity.BaseEntity;
import com.br.backend.viamedia.commons.validation.DomainGuard;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.List;
import java.util.Objects;

/**
 * Zona geográfica de uma campanha (nacional, distrito ou concelho) com o número de vagas que lhe cabe
 * e os concelhos excluídos. Pertence ao agregado {@link Campaign} e só é criada por ele.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Getter
@Entity
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "campaign_zone", indexes = @Index(name = "ux_campaign_zone", columnList = "campaign_id, scope, district, municipality", unique = true))
public class CampaignZone extends BaseEntity {

	@Getter(AccessLevel.NONE)
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "campaign_id", nullable = false, updatable = false)
	private Campaign campaign;

	@Enumerated(EnumType.STRING)
	@Column(name = "scope", nullable = false, length = 15)
	private ZoneScope scope;

	@Column(name = "district", length = 60)
	private String district;

	@Column(name = "municipality", length = 80)
	private String municipality;

	@Column(name = "vehicles", nullable = false)
	private int vehicles;

	@JdbcTypeCode(SqlTypes.ARRAY)
	@Column(name = "excluded_municipalities", columnDefinition = "text[]")
	private String[] excludedMunicipalities;

	CampaignZone(Campaign campaign, ZoneScope scope, String district, String municipality, int vehicles, List<String> excludedMunicipalities) {
		this.campaign = DomainGuard.notNull(campaign, "A campanha");
		this.scope = DomainGuard.notNull(scope, "O âmbito da zona");
		this.district = DomainGuard.optionalMaxLength(district, 60, "O distrito");
		this.municipality = DomainGuard.optionalMaxLength(municipality, 80, "O concelho");
		DomainGuard.require(scope.accepts(this.district, this.municipality), "O distrito e o concelho não correspondem ao âmbito da zona.");
		this.vehicles = DomainGuard.positive(vehicles, "As vagas da zona");
		this.excludedMunicipalities = Objects.requireNonNullElse(excludedMunicipalities, List.<String>of()).toArray(String[]::new);
	}

	public List<String> excludedMunicipalities() {
		return List.of(excludedMunicipalities);
	}

	public boolean covers(String district, String municipality) {
		return ZoneScope.NATIONAL.accepts(this.district, this.municipality)
				|| Objects.equals(this.district, district) && matchesMunicipality(municipality);
	}

	private boolean matchesMunicipality(String candidate) {
		return (municipality == null || municipality.equals(candidate)) && !excludedMunicipalities().contains(candidate);
	}

}
