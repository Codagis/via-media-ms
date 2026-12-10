package com.br.backend.viamedia.fleet.dto;

import com.br.backend.viamedia.fleet.enums.VehicleBodyType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Dados de um veículo no formulário (os mesmos da frota em T-05.02): matrícula, marca e modelo da lista, ano,
 * carroçaria (da lista de tipos), distrito e concelho de origem e zona habitual. Se a marca ou o modelo não estão na lista, a nota explica
 * o carro no pedido de inclusão à Via Media.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 10/12/2026
 */
public record VehicleDataRequest(
		@NotBlank(message = "Indique a matrícula.") @Size(max = 8, message = "Use o formato AA-00-AA.") String plate,
		@NotBlank(message = "Indique a marca.") @Size(max = 60, message = "A marca tem no máximo 60 caracteres.") String brand,
		@NotBlank(message = "Indique o modelo.") @Size(max = 80, message = "O modelo tem no máximo 80 caracteres.") String model,
		@NotNull(message = "Indique o ano do carro.") Short manufactureYear,
		@NotNull(message = "Escolha o tipo de carroçaria.") VehicleBodyType bodyType,
		@NotBlank(message = "Indique o distrito.") @Size(max = 60, message = "O distrito tem no máximo 60 caracteres.") String district,
		@NotBlank(message = "Indique o concelho.") @Size(max = 80, message = "O concelho tem no máximo 80 caracteres.") String municipality,
		@Size(max = 150, message = "A zona habitual tem no máximo 150 caracteres.") String habitualZone,
		@Size(max = 500, message = "As observações têm no máximo 500 caracteres.") String modelRequestNote) {
}
