package com.br.backend.viamedia.plan.repository;

import com.br.backend.viamedia.plan.entity.ServicePlan;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

/**
 * Repositório dos planos de serviço. A escrita usa a entidade {@link ServicePlan}; as consultas de leitura estão
 * em {@link ServicePlanCustomRepository}, implementadas com SQL nativo em {@link ServicePlanRepositoryImpl}.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 08/12/2026
 */
public interface ServicePlanRepository extends JpaRepository<ServicePlan, UUID>, ServicePlanCustomRepository {
}
