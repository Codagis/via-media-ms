package com.br.backend.viamedia.plan.entity;

import com.br.backend.viamedia.commons.entity.AuditableEntity;
import com.br.backend.viamedia.commons.validation.DomainGuard;
import com.br.backend.viamedia.commons.vo.Money;
import com.br.backend.viamedia.plan.enums.PlanFeature;
import jakarta.persistence.AttributeOverride;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/**
 * Plano de serviço contratado pelas empresas de publicidade (Básico, Profissional, Completo...). Define
 * o preço por veículo ativo e por mês e as funcionalidades que desbloqueia. Lançar campanhas está sempre
 * incluído.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Getter
@Entity
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "service_plan")
public class ServicePlan extends AuditableEntity {

	@Column(name = "name", nullable = false, unique = true, length = 80)
	private String name;

	@Column(name = "description", nullable = false, length = 500)
	private String description;

	@Embedded
	@AttributeOverride(name = "amount", column = @Column(name = "price_per_vehicle", nullable = false, precision = 10, scale = 2))
	private Money pricePerVehicle;

	@Column(name = "archived", nullable = false)
	private boolean archived;

	@Getter(AccessLevel.NONE)
	@ElementCollection(fetch = FetchType.EAGER)
	@CollectionTable(name = "service_plan_feature", joinColumns = @JoinColumn(name = "plan_id", nullable = false))
	@Enumerated(EnumType.STRING)
	@Column(name = "feature", nullable = false, length = 30)
	private Set<PlanFeature> features = new HashSet<>();

	public ServicePlan(String name, String description, Money pricePerVehicle, Set<PlanFeature> features) {
		revise(name, description, pricePerVehicle, features);
	}

	public void revise(String name, String description, Money pricePerVehicle, Set<PlanFeature> features) {
		this.name = DomainGuard.maxLength(name, 80, "O nome do plano");
		this.description = DomainGuard.maxLength(description, 500, "A descrição do plano");
		this.pricePerVehicle = DomainGuard.notNull(pricePerVehicle, "O preço por veículo");
		this.features.clear();
		this.features.addAll(DomainGuard.notNull(features, "As funcionalidades"));
	}

	public void archive() {
		this.archived = true;
	}

	public void restore() {
		this.archived = false;
	}

	public boolean includes(PlanFeature feature) {
		return features.contains(feature);
	}

	public Set<PlanFeature> features() {
		return Set.copyOf(features);
	}

	@PrePersist
	@PreUpdate
	private void ensureMandatoryFeatures() {
		Arrays.stream(PlanFeature.values()).filter(PlanFeature::isIncludedInEveryPlan).forEach(features::add);
	}

}
