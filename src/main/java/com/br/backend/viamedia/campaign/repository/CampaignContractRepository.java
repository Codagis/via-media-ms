package com.br.backend.viamedia.campaign.repository;

import com.br.backend.viamedia.campaign.entity.CampaignContract;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

/**
 * Repositório dos contratos (termos congelados) das campanhas: só inserção; a leitura está em {@link
 * CampaignCustomRepository#findLatestContract(UUID)}.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 15/12/2026
 */
public interface CampaignContractRepository extends JpaRepository<CampaignContract, UUID> {
}
