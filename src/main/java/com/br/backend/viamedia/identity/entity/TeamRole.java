package com.br.backend.viamedia.identity.entity;

import com.br.backend.viamedia.commons.entity.AuditableEntity;
import com.br.backend.viamedia.commons.validation.DomainGuard;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/**
 * Cargo da equipa da Via Media (Administração, Operações, Financeiro ou personalizado): um conjunto de
 * permissões por área do painel ("none", "view" ou "manage"), guardado em JSON. Os cargos de base podem
 * ser ajustados mas não apagados.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Getter
@Entity
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "team_role")
public class TeamRole extends AuditableEntity {

	@Column(name = "name", nullable = false, unique = true, length = 80)
	private String name;

	@Column(name = "description", nullable = false, length = 300)
	private String description;

	@Column(name = "built_in", nullable = false, updatable = false)
	private boolean builtIn;

	@JdbcTypeCode(SqlTypes.JSON)
	@Column(name = "permissions", nullable = false, columnDefinition = "jsonb")
	private String permissions;

	public TeamRole(String name, String description, String permissions) {
		revise(name, description, permissions);
	}

	public void revise(String name, String description, String permissions) {
		this.name = DomainGuard.maxLength(name, 80, "O nome do cargo");
		this.description = DomainGuard.maxLength(description, 300, "A descrição do cargo");
		this.permissions = DomainGuard.notBlank(permissions, "As permissões");
	}

	public void ensureDeletable() {
		DomainGuard.require(!builtIn, "Os cargos de base não podem ser apagados.");
	}

}
