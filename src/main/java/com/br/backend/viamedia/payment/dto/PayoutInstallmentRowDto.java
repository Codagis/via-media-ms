package com.br.backend.viamedia.payment.dto;

import com.br.backend.viamedia.payment.enums.PayoutStatus;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Prestação já pedida por uma conta numa campanha (T-04.04): número, estado e data. Preenchido pelo {@code BeanPropertyRowMapper}.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 24/12/2026
 */
@Data
public class PayoutInstallmentRowDto {

	private UUID id;

	private UUID campaignId;

	private int installment;

	private PayoutStatus status;

	private LocalDate dueOn;

	private BigDecimal amount;

	private BigDecimal vatAmount;

}
