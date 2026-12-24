package com.br.backend.viamedia.payment.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Valor e data que a agência combinou com a marca para o pagamento de uma campanha (T-02.09).
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 24/12/2026
 */
public record BrandPaymentRequest(
		@NotNull(message = "Indique o valor.")
		@DecimalMin(value = "0.01", message = "Indique um valor maior que zero.")
		@Digits(integer = 10, fraction = 2, message = "O valor pode ter até 10 algarismos e 2 casas decimais.")
		BigDecimal amount,
		@NotNull(message = "Indique a data.") LocalDate dueOn) {
}
