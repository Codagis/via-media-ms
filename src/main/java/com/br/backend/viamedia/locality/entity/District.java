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
 * Distrito ou região autónoma de Portugal, na ordem em que aparece nas listas. Dado de referência, só de leitura:
 * muda com uma nova migração.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 09/12/2026
 */
@Entity
@Immutable
@Table(name = "district")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class District extends BaseEntity {

	@Column(name = "name", nullable = false, length = 60)
	private String name;

	@Column(name = "position", nullable = false)
	private short position;

}
