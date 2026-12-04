package com.br.backend.viamedia.organization.enums;

import com.br.backend.viamedia.commons.enums.DomainEnum;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Regime de IVA do independente. As frotas faturam sempre com IVA.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Getter
@RequiredArgsConstructor
public enum VatRegime implements DomainEnum {

	EXEMPT("Isento", "Isento de IVA.", false),

	NORMAL("Normal", "Fatura com IVA.", true);

	private final String label;

	private final String description;

	private final boolean vatCharged;

}
