package com.br.backend.viamedia.document.dto;

import com.br.backend.viamedia.document.enums.DocumentKind;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

/**
 * Envio de um documento depois de entrar: o tipo (Cartão de Cidadão ou certificado de matrícula), o veículo quando é
 * o certificado de matrícula, e os ids da frente e do verso, já enviados com {@code POST /api/v1/files/uploads}.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 10/12/2026
 */
public record DocumentSubmissionRequest(
		@NotNull(message = "Indique o tipo de documento.") DocumentKind kind,
		UUID vehicleId,
		@NotNull(message = "Envie a frente do documento.") UUID frontFileId,
		@NotNull(message = "Envie o verso do documento.") UUID backFileId) {
}
