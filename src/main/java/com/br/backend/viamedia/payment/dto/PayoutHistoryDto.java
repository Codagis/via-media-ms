package com.br.backend.viamedia.payment.dto;

import com.br.backend.viamedia.payment.enums.PayoutStatus;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Data;

import java.time.Instant;
import java.util.UUID;

/**
 * Uma mudança de estado de um pedido de pagamento (T-04.04): quando, para que estado, quem e a nota. Preenchido pelo {@code BeanPropertyRowMapper}.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 24/12/2026
 */
@Data
public class PayoutHistoryDto {

	@JsonIgnore
	private UUID payoutId;

	private Instant at;

	private PayoutStatus status;

	private String by;

	private String note;

}
