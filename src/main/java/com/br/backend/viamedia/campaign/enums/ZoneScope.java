package com.br.backend.viamedia.campaign.enums;

import com.br.backend.viamedia.commons.enums.DomainEnum;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Abrangência geográfica de uma zona da campanha e as regras de distrito e concelho de cada uma.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Getter
@RequiredArgsConstructor
public enum ZoneScope implements DomainEnum {

	NATIONAL("Nacional", "Todo o país; sem distrito nem concelho.", false, false),

	DISTRICT("Distrital", "Um distrito inteiro; sem concelho.", true, false),

	MUNICIPALITY("Concelho", "Um concelho dentro de um distrito.", true, true);

	private final String label;

	private final String description;

	private final boolean districtRequired;

	private final boolean municipalityRequired;

	public boolean accepts(String district, String municipality) {
		return districtRequired == (district != null) && municipalityRequired == (municipality != null);
	}

}
