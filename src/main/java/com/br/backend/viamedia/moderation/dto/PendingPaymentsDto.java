package com.br.backend.viamedia.moderation.dto;

import lombok.Data;

import java.math.BigDecimal;

/**
 * O que a conta ainda tem por receber: quantos pagamentos e o total, sem IVA. Preenchido pelo
 * {@code BeanPropertyRowMapper} a partir dos aliases da consulta.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 10/12/2026
 */
@Data
public class PendingPaymentsDto {

	private long count;

	private BigDecimal amount;

}
