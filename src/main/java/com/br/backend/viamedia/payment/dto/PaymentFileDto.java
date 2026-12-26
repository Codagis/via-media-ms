package com.br.backend.viamedia.payment.dto;

/**
 * Ficheiro de transferências gerado para descarregar: o nome e o conteúdo (SEPA XML).
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 24/12/2026
 */
public record PaymentFileDto(String fileName, byte[] content) {
}
