package com.br.backend.viamedia.retention.dto;

import lombok.Data;

import java.util.UUID;

/**
 * Um ficheiro de uma foto ou de um documento que a limpeza vai apagar: o registo dono (foto ou documento), o
 * ficheiro e onde está no armazenamento. Preenchido pelo {@code BeanPropertyRowMapper} a partir dos aliases.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 10/12/2026
 */
@Data
public class RetainedFileDto {

	private UUID ownerId;

	private UUID fileId;

	private String bucket;

	private String objectKey;

}
