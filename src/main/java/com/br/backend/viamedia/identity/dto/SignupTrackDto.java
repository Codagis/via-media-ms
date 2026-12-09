package com.br.backend.viamedia.identity.dto;

import java.util.UUID;

/**
 * Registo do funil de cadastro: o id a enviar nos passos seguintes e no próprio cadastro.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 08/12/2026
 */
public record SignupTrackDto(UUID id) {
}
