package com.br.backend.viamedia.campaign.repository;

import com.br.backend.viamedia.campaign.entity.CampaignVehicle;
import com.br.backend.viamedia.campaign.enums.CampaignVehicleStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Repositório dos carros de cada campanha. As consultas do painel estão em {@link CampaignVehicleCustomRepository},
 * implementadas com SQL nativo em {@link CampaignVehicleRepositoryImpl}.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 15/12/2026
 */
public interface CampaignVehicleRepository extends JpaRepository<CampaignVehicle, UUID>, CampaignVehicleCustomRepository {

	List<CampaignVehicle> findByCampaignIdAndStatusIn(UUID campaignId, Collection<CampaignVehicleStatus> statuses);

	boolean existsByCampaignIdAndStatusIn(UUID campaignId, Collection<CampaignVehicleStatus> statuses);

	Optional<CampaignVehicle> findByIdAndCampaignId(UUID id, UUID campaignId);

}
