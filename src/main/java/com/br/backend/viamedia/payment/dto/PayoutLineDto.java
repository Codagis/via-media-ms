package com.br.backend.viamedia.payment.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Data;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Um carro num pedido de pagamento (T-04.04): matrícula, motorista da frota e valor sem IVA. Preenchido pelo {@code BeanPropertyRowMapper}.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 24/12/2026
 */
@Data
public class PayoutLineDto {

	@JsonIgnore
	private UUID payoutId;

	@JsonIgnore
	private UUID campaignId;

	private UUID campaignVehicleId;

	private String plate;

	private String driverName;

	private BigDecimal amount;

}
