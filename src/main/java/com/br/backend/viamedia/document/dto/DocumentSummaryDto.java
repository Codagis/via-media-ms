package com.br.backend.viamedia.document.dto;

import com.br.backend.viamedia.document.enums.DocumentKind;
import com.br.backend.viamedia.document.enums.DocumentOwnerType;
import com.br.backend.viamedia.document.enums.DocumentStatus;
import lombok.Data;

import java.time.Instant;
import java.util.UUID;

/**
 * Documento enviado por uma conta: o tipo, a quem pertence, o estado da validação, o motivo (só quando recusado), os
 * ficheiros da frente e do verso (id e nome original) e quando foi enviado. Preenchido pelo
 * {@code BeanPropertyRowMapper} a partir dos aliases da consulta.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 14/12/2026
 */
@Data
public class DocumentSummaryDto {

	private UUID id;

	private DocumentKind kind;

	private DocumentOwnerType ownerType;

	private UUID ownerId;

	private DocumentStatus status;

	private String reviewNote;

	private UUID frontFileId;

	private String frontFileName;

	private UUID backFileId;

	private String backFileName;

	private Instant submittedAt;

}
