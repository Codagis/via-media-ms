package com.br.backend.viamedia.campaign.dto;

import com.br.backend.viamedia.installation.enums.PhotoAngle;

import java.time.Instant;
import java.util.UUID;

/**
 * Foto tirada no fim da instalação, com um link temporário e a data, sem a localização nem quem a tirou.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 15/12/2026
 */
public record ReportPhotoDto(UUID id, PhotoAngle angle, String url, Instant urlExpiresAt, Instant capturedAt) {
}
