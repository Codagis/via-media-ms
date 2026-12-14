package com.br.backend.viamedia.organization.dto;

import com.br.backend.viamedia.organization.enums.IbanRequestStatus;
import lombok.Data;

import java.time.Instant;
import java.util.UUID;

/**
 * Pedido de alteração do IBAN de uma conta: o IBAN pedido (mascarado), o estado, o motivo da recusa, se já tem o
 * comprovativo bancário e quando foi pedido. Preenchido pelo {@code BeanPropertyRowMapper} a partir dos aliases da
 * consulta.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 14/12/2026
 */
@Data
public class IbanRequestDto {

	private UUID id;

	private String iban;

	private IbanRequestStatus status;

	private String note;

	private boolean proofSent;

	private Instant requestedAt;

}
