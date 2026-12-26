package com.br.backend.viamedia.payment.repository;

import com.br.backend.viamedia.campaign.enums.PaymentResponsibility;
import com.br.backend.viamedia.payment.dto.BeneficiaryRowDto;
import com.br.backend.viamedia.payment.dto.DirectBeneficiaryRowDto;
import com.br.backend.viamedia.payment.dto.PayoutCampaignRowDto;
import com.br.backend.viamedia.payment.dto.PayoutHistoryDto;
import com.br.backend.viamedia.payment.dto.PayoutInstallmentRowDto;
import com.br.backend.viamedia.payment.dto.PayoutLineDto;
import com.br.backend.viamedia.payment.dto.PayoutRequestDto;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Consultas de leitura dos pedidos de pagamento, sempre limitadas à conta que recebe.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 24/12/2026
 */
public interface PayoutRequestCustomRepository {

	Optional<BeneficiaryRowDto> findBeneficiary(UUID organizationId);

	List<PayoutCampaignRowDto> findPayoutCampaigns(UUID organizationId);

	List<PayoutLineDto> findPayableVehicles(UUID organizationId);

	List<PayoutInstallmentRowDto> findInstallments(UUID organizationId);

	List<PayoutRequestDto> findForBeneficiary(UUID organizationId);

	List<PayoutLineDto> findLines(UUID organizationId);

	List<PayoutHistoryDto> findHistory(UUID organizationId);

	Optional<UUID> findByInvoiceFile(UUID organizationId, UUID invoiceFileId);

	List<UUID> findReviewerIds(PaymentResponsibility paidBy, UUID agencyOrgId);

	Optional<String> findUserName(UUID userId);

	List<PayoutRequestDto> findForPayerAgency(UUID agencyOrgId);

	List<PayoutLineDto> findLinesForPayerAgency(UUID agencyOrgId);

	List<PayoutHistoryDto> findHistoryForPayerAgency(UUID agencyOrgId);

	List<DirectBeneficiaryRowDto> findDirectBeneficiaries(UUID agencyOrgId);

	List<UUID> findViaMediaPayoutIds(UUID campaignId, int installment);

	List<UUID> findBeneficiaryUserIds(UUID organizationId);

	boolean isPaymentFileSharedWith(UUID fileId, UUID organizationId, boolean agencyAdmin);

}
