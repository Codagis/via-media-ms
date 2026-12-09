package com.br.backend.viamedia.locality.entity;

import com.br.backend.viamedia.commons.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Immutable;

import java.util.UUID;

/**
 * Concelho de um distrito ou região autónoma. Dado de referência, só de leitura: muda com uma nova migração.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 09/12/2026
 */
@Entity
@Immutable
@Table(name = "municipality", indexes = @Index(name = "ix_municipality_district", columnList = "district_id, position"))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Municipality extends BaseEntity {

	@Column(name = "district_id", nullable = false)
	private UUID districtId;

	@Column(name = "name", nullable = false, length = 80)
	private String name;

	@Column(name = "position", nullable = false)
	private short position;

}
