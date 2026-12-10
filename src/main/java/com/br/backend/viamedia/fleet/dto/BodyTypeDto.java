package com.br.backend.viamedia.fleet.dto;

import com.br.backend.viamedia.fleet.enums.VehicleBodyType;

/**
 * Um tipo de carroçaria para a lista do formulário de veículo: o código, que é o valor a enviar, e o nome a mostrar.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 10/12/2026
 */
public record BodyTypeDto(VehicleBodyType code, String label) {
}
