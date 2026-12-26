package com.br.backend.viamedia.payment.repository;

import com.br.backend.viamedia.payment.dto.BillableCampaignRowDto;
import com.br.backend.viamedia.payment.dto.BillableVehicleRowDto;
import com.br.backend.viamedia.payment.dto.PaymentCampaignDto;
import com.br.backend.viamedia.payment.dto.ReceivableDto;
import com.br.backend.viamedia.payment.enums.ReceivableLeg;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Consultas de leitura dos pagamentos entre empresas, sempre limitadas às campanhas da agência.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 24/12/2026
 */
public interface ReceivableCustomRepository {

	List<ReceivableDto> findForAgency(UUID agencyOrgId, ReceivableLeg leg);

	Optional<ReceivableDto> findForAgency(UUID agencyOrgId, ReceivableLeg leg, UUID receivableId);

	List<PaymentCampaignDto> findPaymentCampaigns(UUID agencyOrgId);

	List<UUID> findBrandUserIds(UUID receivableId);

	List<UUID> findDueToOverdue(LocalDate today);

	List<BillableCampaignRowDto> findCampaignsToBill();

	List<BillableVehicleRowDto> findBillableVehicles(UUID campaignId);

	boolean isPlatformInstallmentPaid(UUID campaignId, int installment);

	List<ReceivableDto> findOpenPlatformInstallmentsDueBy(LocalDate limit);

	List<UUID> findAgencyAdminIds(UUID agencyOrgId);

}
