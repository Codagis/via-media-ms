package com.br.backend.viamedia.campaign.repository;

import com.br.backend.viamedia.campaign.entity.Campaign;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

/**
 * Repositório das campanhas. As consultas de leitura estão em {@link CampaignCustomRepository}, implementadas
 * com SQL nativo em {@link CampaignRepositoryImpl}.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 15/12/2026
 */
public interface CampaignRepository extends JpaRepository<Campaign, UUID>, CampaignCustomRepository {
}
