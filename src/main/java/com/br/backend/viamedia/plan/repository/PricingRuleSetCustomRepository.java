package com.br.backend.viamedia.plan.repository;

import java.util.Optional;

/**
 * Consultas de leitura das regras de preço.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 15/12/2026
 */
public interface PricingRuleSetCustomRepository {

	Optional<String> findActiveRules();

}
