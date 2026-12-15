package com.br.backend.viamedia.plan.repository;

import com.br.backend.viamedia.plan.entity.PricingRuleSet;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

/**
 * Repositório das versões das regras de preço. As consultas de leitura estão em
 * {@link PricingRuleSetCustomRepository}, implementadas com SQL nativo em {@link PricingRuleSetRepositoryImpl}.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 15/12/2026
 */
public interface PricingRuleSetRepository extends JpaRepository<PricingRuleSet, UUID>, PricingRuleSetCustomRepository {
}
