package com.br.backend.viamedia.campaign.dto;

import com.br.backend.viamedia.campaign.enums.ApplicationType;
import com.br.backend.viamedia.campaign.enums.VinylSize;
import com.br.backend.viamedia.commons.enums.VehicleCategory;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;

/**
 * Pedido da sugestão de preço (T-02.02): categorias, distritos das zonas, período, locais de aplicação, tamanho do
 * vinil e número de carros. O valor por mês é opcional: sem ele, vale a sugestão do cálculo. O preço do plano vem
 * da conta da sessão, nunca do pedido.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 15/12/2026
 */
public record PricingQuoteRequest(
		@DecimalMin(value = "0.01", message = "O valor por mês tem de ser positivo.") @Digits(integer = 8, fraction = 2, message = "Use no máximo duas casas decimais.")
		BigDecimal monthlyAmount,
		@NotEmpty(message = "Escolha pelo menos uma categoria.") Set<@NotNull VehicleCategory> categories,
		@Size(max = 50, message = "Indique no máximo 50 distritos.") List<@NotNull @Size(max = 60) String> districts,
		@NotNull(message = "Indique a data de início.") LocalDate startsOn,
		@NotNull(message = "Indique a data de fim.") LocalDate endsOn,
		@NotEmpty(message = "Escolha pelo menos um local de aplicação.") Set<@NotNull ApplicationType> applicationTypes,
		@NotNull(message = "Escolha o tamanho do vinil.") VinylSize vinylSize,
		@NotNull(message = "Indique o número de carros.") @Positive(message = "Indique o número de carros.") Integer vehiclesRequired) {
}
