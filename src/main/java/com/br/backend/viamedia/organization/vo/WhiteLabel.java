package com.br.backend.viamedia.organization.vo;

import com.br.backend.viamedia.commons.vo.FileReference;
import com.br.backend.viamedia.commons.vo.HexColor;
import jakarta.persistence.AttributeOverride;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.Embedded;

/**
 * Marca própria (white label) de uma empresa de publicidade: logótipo guardado na nuvem e cores
 * primária e secundária aplicadas ao painel e às comunicações.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Embeddable
public record WhiteLabel(
		@Embedded
		@AttributeOverride(name = "fileId", column = @Column(name = "white_label_logo_file_id"))
		@AttributeOverride(name = "url", column = @Column(name = "white_label_logo_url", length = FileReference.MAXIMUM_URL_LENGTH))
		FileReference logo,
		@Embedded
		@AttributeOverride(name = "value", column = @Column(name = "white_label_primary_color", length = 7))
		HexColor primaryColor,
		@Embedded
		@AttributeOverride(name = "value", column = @Column(name = "white_label_secondary_color", length = 7))
		HexColor secondaryColor) {

}
