package com.br.backend.viamedia.document.repository;

import com.br.backend.viamedia.document.dto.DocumentSummaryDto;
import com.br.backend.viamedia.document.enums.DocumentKind;
import com.br.backend.viamedia.document.enums.DocumentOwnerType;
import com.br.backend.viamedia.document.enums.DocumentStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Types;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Consultas nativas dos documentos: os documentos de uma conta, com filtros opcionais pelo tipo de titular e pelo
 * titular, e se um titular já tem um documento do mesmo tipo à espera de validação.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 14/12/2026
 */
@Repository
@RequiredArgsConstructor
public class PlatformDocumentRepositoryImpl implements PlatformDocumentCustomRepository {

	private final NamedParameterJdbcTemplate namedParameterJdbcTemplate;

	@Override
	public List<DocumentSummaryDto> findByOrganization(UUID organizationId, DocumentOwnerType ownerType, UUID ownerId) {

		String documentoRecusado = DocumentStatus.REJECTED.name();
		String tipoTitular = Optional.ofNullable(ownerType).map(DocumentOwnerType::name).orElse(null);

		MapSqlParameterSource params = new MapSqlParameterSource();
		params.addValue("organizationId", organizationId);
		params.addValue("documentoRecusado", documentoRecusado);
		params.addValue("tipoTitular", tipoTitular, Types.VARCHAR);
		params.addValue("titularId", ownerId, Types.OTHER);

		String sql = """
				SELECT
				    doc.id id,
				    doc.kind kind,
				    doc.owner_type ownerType,
				    doc.owner_id ownerId,
				    doc.status status,
				    CASE WHEN doc.status = :documentoRecusado THEN doc.review_note END reviewNote,
				    doc.front_file_id frontFileId,
				    frt.original_name frontFileName,
				    doc.back_file_id backFileId,
				    bck.original_name backFileName,
				    doc.created_at submittedAt
				FROM document doc
				INNER JOIN stored_file frt ON frt.id = doc.front_file_id
				LEFT JOIN stored_file bck ON bck.id = doc.back_file_id
				WHERE doc.organization_id = :organizationId
				  AND (CAST(:tipoTitular AS varchar) IS NULL OR doc.owner_type = :tipoTitular)
				  AND (CAST(:titularId AS uuid) IS NULL OR doc.owner_id = :titularId)
				ORDER BY doc.created_at DESC
				""";

		return namedParameterJdbcTemplate.query(sql, params, new BeanPropertyRowMapper<>(DocumentSummaryDto.class));
	}

	@Override
	public boolean existsInReview(DocumentOwnerType ownerType, UUID ownerId, DocumentKind kind) {

		List<String> documentosPorValidar = List.of(DocumentStatus.UPLOADED.name(), DocumentStatus.VERIFYING.name(), DocumentStatus.MANUAL_REVIEW.name());

		MapSqlParameterSource params = new MapSqlParameterSource();
		params.addValue("tipoTitular", ownerType.name());
		params.addValue("titularId", ownerId);
		params.addValue("tipoDocumento", kind.name());
		params.addValue("documentosPorValidar", documentosPorValidar);

		String sql = """
				SELECT EXISTS (
				    SELECT 1
				    FROM document doc
				    WHERE doc.owner_type = :tipoTitular
				      AND doc.owner_id = :titularId
				      AND doc.kind = :tipoDocumento
				      AND doc.status IN (:documentosPorValidar)
				)
				""";

		return Boolean.TRUE.equals(namedParameterJdbcTemplate.queryForObject(sql, params, Boolean.class));
	}

}
