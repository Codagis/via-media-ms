package com.br.backend.viamedia.campaign.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Marcação da instalação ou da remoção do vinil: data, hora e morada.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 15/12/2026
 */
public record ScheduledPlaceRequest(
		@NotNull(message = "Indique a data.") LocalDate date,
		@NotNull(message = "Indique a hora.") LocalTime time,
		@NotBlank(message = "Indique a morada.") @Size(max = 300, message = "A morada tem no máximo 300 caracteres.") String location) {
}
