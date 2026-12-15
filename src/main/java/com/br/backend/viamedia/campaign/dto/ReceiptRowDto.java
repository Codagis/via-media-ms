package com.br.backend.viamedia.campaign.dto;

import com.br.backend.viamedia.payment.enums.PayoutStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Data;

/**
 * Recibo verde ou fatura-recibo enviado por um participante da campanha. O beneficiário só aparece pelo nome quando é uma frota: o independente é sempre «Motorista independente».
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 15/12/2026
 */
@Data
public class ReceiptRowDto {

	private UUID payoutId;

	private int installment;

	private String beneficiaryName;

	private String fileName;

	private BigDecimal amount;

	private Instant uploadedAt;

	private PayoutStatus status;

	@JsonIgnore
	private UUID fileId;

}
