package com.br.backend.viamedia.commons.vo;

import com.br.backend.viamedia.commons.validation.DomainGuard;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.Embedded;

/**
 * Pessoa de contacto de uma empresa (por exemplo, o gerente): nome, e-mail e telefone.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Embeddable
public record ContactPerson(
		@Column(name = "contact_name", length = 150) String name,
		@Embedded EmailAddress email,
		@Embedded PhoneNumber phone) {

	public ContactPerson {
		name = DomainGuard.maxLength(name, 150, "O nome do contacto");
		DomainGuard.notNull(email, "O e-mail do contacto");
	}

}
