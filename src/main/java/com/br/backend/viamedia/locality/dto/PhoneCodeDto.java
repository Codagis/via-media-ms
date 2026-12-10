package com.br.backend.viamedia.locality.dto;

import lombok.Data;

/**
 * Indicativo de telefone: o indicativo sem o sinal +, o código ISO do país e o nome do país.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 09/12/2026
 */
@Data
public class PhoneCodeDto {

	private String dialCode;

	private String isoCode;

	private String country;

}
