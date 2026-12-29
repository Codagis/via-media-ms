package com.br.backend.viamedia.plan.repository;

import com.br.backend.viamedia.plan.entity.PlanCharge;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

/**
 * Repositório das faturas do plano. A escrita usa a entidade {@link PlanCharge}; as consultas de leitura estão em
 * {@link PlanChargeCustomRepository}, com SQL nativo em {@link PlanChargeRepositoryImpl}.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 24/12/2026
 */
public interface PlanChargeRepository extends JpaRepository<PlanCharge, UUID>, PlanChargeCustomRepository {
}
