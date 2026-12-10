package com.br.backend.viamedia.identity.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

/**
 * Um pagamento na exportação RGPD: da Via Media (ou da agência) ao motorista independente, ou da frota ao
 * motorista com carro próprio.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 10/12/2026
 */
@Data
public class ExportedPaymentDto {

	private String source;

	private String campaignTitle;

	private BigDecimal amount;

	private String status;

	private LocalDate dueOn;

	private Instant paidAt;

}
