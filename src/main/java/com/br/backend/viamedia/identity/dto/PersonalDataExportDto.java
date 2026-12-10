package com.br.backend.viamedia.identity.dto;

import java.time.Instant;
import java.util.List;

/**
 * O ficheiro «Exportar os meus dados» (US-22.02, direito de acesso do RGPD): o perfil, os veículos, as campanhas, os
 * pagamentos e os consentimentos da pessoa.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 10/12/2026
 */
public record PersonalDataExportDto(
		Instant generatedAt,
		ExportedProfileDto profile,
		List<ExportedVehicleDto> vehicles,
		List<ExportedCampaignDto> campaigns,
		List<ExportedPaymentDto> payments,
		List<ExportedConsentDto> consents) {
}
