package com.br.backend.viamedia.retention.dto;

/**
 * O que uma volta da limpeza RGPD apagou.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 10/12/2026
 */
public record RetentionReportDto(long gpsPoints, long photos, long identityDocuments) {
}
