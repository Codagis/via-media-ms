package com.br.backend.viamedia.campaign.vo;

import com.br.backend.viamedia.commons.validation.DomainGuard;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.util.UUID;

/**
 * Anunciante de uma campanha: a conta do anunciante, quando existe na plataforma, e o nome mostrado aos
 * participantes.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Embeddable
public record AdvertiserIdentity(
		@Column(name = "advertiser_org_id") UUID organizationId,
		@Column(name = "advertiser_name", length = 200) String name) {

	public AdvertiserIdentity {
		name = DomainGuard.maxLength(name, 200, "O nome do anunciante");
	}

}
