package com.br.backend.viamedia.campaign.dto;

import com.br.backend.viamedia.campaign.enums.ApplicationType;
import com.br.backend.viamedia.campaign.enums.CampaignAudience;
import com.br.backend.viamedia.campaign.enums.VinylSize;
import com.br.backend.viamedia.commons.enums.VehicleCategory;
import com.br.backend.viamedia.organization.enums.DamagePolicy;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Dados do formulário da campanha (T-02.02), usados para criar e para editar o rascunho. O total de vagas vem da
 * soma das zonas e quem paga aos participantes vem do pacote da empresa de publicidade. Os padrões da empresa
 * (remoção pelo instalador, condições de remoção, prazo de reclamação e política de danos) são opcionais: quando
 * faltam, valem os padrões da empresa. Na edição, {@code version} é obrigatório.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 15/12/2026
 */
public record CampaignRequest(
		UUID advertiserOrgId,
		@NotBlank(message = "Indique o título da campanha.") @Size(max = 200, message = "O título tem no máximo 200 caracteres.") String title,
		UUID logoFileId,
		@NotNull(message = "Indique o valor por mês em cada carro.") @DecimalMin(value = "0.01", message = "Indique o valor por mês em cada carro.")
		@Digits(integer = 8, fraction = 2, message = "Use no máximo duas casas decimais.") BigDecimal monthlyAmount,
		@NotNull(message = "Indique o plano de pagamento.") @Valid PaymentPlanRequest paymentPlan,
		@NotNull(message = "Indique a data de início.") LocalDate startsOn,
		@NotNull(message = "Indique a data de fim.") LocalDate endsOn,
		@NotEmpty(message = "Indique pelo menos uma zona.") @Size(max = 50, message = "Indique no máximo 50 zonas.") List<@NotNull @Valid CampaignZoneRequest> zones,
		@NotEmpty(message = "Escolha pelo menos uma categoria.") Set<@NotNull VehicleCategory> categories,
		CampaignAudience audience,
		@NotEmpty(message = "Escolha pelo menos um local de aplicação.") Set<@NotNull ApplicationType> applicationTypes,
		@Size(max = 20, message = "Indique no máximo 20 itens no interior.") List<@NotBlank @Size(max = 100) String> interiorItems,
		@NotNull(message = "Escolha o tamanho do vinil.") VinylSize vinylSize,
		@PositiveOrZero(message = "A quilometragem mínima não pode ser negativa.") Integer minDailyKm,
		@NotNull(message = "Indique a data, a hora e o local da instalação.") @Valid ScheduledPlaceRequest installation,
		@Valid ScheduledPlaceRequest removal,
		Boolean removalByInstaller,
		@Size(max = 2000, message = "As condições de remoção têm no máximo 2000 caracteres.") String removalConditions,
		@Min(value = 0, message = "O prazo de reclamação vai de 0 a 365 dias.") @Max(value = 365, message = "O prazo de reclamação vai de 0 a 365 dias.") Integer claimDays,
		DamagePolicy damagePolicy,
		@Size(max = 30, message = "Indique no máximo 30 regras de instalação.") List<@NotBlank @Size(max = 300) String> installRules,
		@Size(max = 5000, message = "As condições têm no máximo 5000 caracteres.") String conditions,
		Long version) {
}
