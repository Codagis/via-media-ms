package com.br.backend.viamedia.locality.entity;

import com.br.backend.viamedia.commons.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Immutable;

/**
 * Indicativo de telefone de um país, para a escolha do indicativo nos formulários. Dado de referência, só de
 * leitura: muda com uma nova migração.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 09/12/2026
 */
@Entity
@Immutable
@Table(name = "phone_country_code")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class PhoneCountryCode extends BaseEntity {

	@Column(name = "dial_code", nullable = false, length = 4)
	private String dialCode;

	@Column(name = "iso_code", nullable = false, length = 2)
	private String isoCode;

	@Column(name = "country", nullable = false, length = 60)
	private String country;

	@Column(name = "position", nullable = false)
	private short position;

}
