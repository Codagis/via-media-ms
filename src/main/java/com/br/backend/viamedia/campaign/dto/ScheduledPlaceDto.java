package com.br.backend.viamedia.campaign.dto;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Marcação da instalação ou da remoção: data, hora e morada.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 15/12/2026
 */
public record ScheduledPlaceDto(LocalDate date, LocalTime time, String location) {
}
