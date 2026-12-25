package com.br.backend.viamedia.payment.dto;

import com.br.backend.viamedia.payment.enums.FiscalDocumentType;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Documento fiscal de um pedido de pagamento (T-04.04): recibo verde ou fatura-recibo, ficheiro, número, valor e envio.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 24/12/2026
 */
public record FiscalDocumentDto(FiscalDocumentType docType, UUID fileId, String fileName, String number, BigDecimal amount, Instant uploadedAt) {
}
