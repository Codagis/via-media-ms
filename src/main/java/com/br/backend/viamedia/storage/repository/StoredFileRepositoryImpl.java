package com.br.backend.viamedia.storage.repository;

import com.br.backend.viamedia.storage.dto.StoredFileDto;
import com.br.backend.viamedia.storage.enums.StoredFileStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Consultas nativas aos ficheiros guardados.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 08/12/2026
 */
@Repository
@RequiredArgsConstructor
public class StoredFileRepositoryImpl implements StoredFileCustomRepository {

	private final NamedParameterJdbcTemplate namedParameterJdbcTemplate;

	@Override
	public Optional<StoredFileDto> findDetails(UUID fileId) {
		return findDetails(List.of(fileId)).stream().findFirst();
	}

	@Override
	public List<StoredFileDto> findDetails(Collection<UUID> fileIds) {

		if (fileIds.isEmpty()) {
			return List.of();
		}

		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("fileIds", fileIds);

		String sql = """
				SELECT
				    stf.id id,
				    stf.provider provider,
				    stf.bucket bucket,
				    stf.object_key objectKey,
				    stf.url url,
				    stf.visibility visibility,
				    stf.original_name originalName,
				    stf.content_type contentType,
				    stf.size_bytes sizeBytes,
				    stf.sha256 sha256,
				    stf.uploaded_by uploadedBy,
				    stf.status status,
				    stf.created_at createdAt
				FROM stored_file stf
				WHERE stf.id IN (:fileIds)
				ORDER BY stf.created_at, stf.id
				""";

		return namedParameterJdbcTemplate.query(sql, params, new BeanPropertyRowMapper<>(StoredFileDto.class));
	}

	@Override
	public List<StoredFileDto> findPendingCreatedBefore(Instant limit, int maximumResults) {

		String estadoPendente = StoredFileStatus.PENDING.name();

		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("estadoPendente", estadoPendente)
				.addValue("criadoAntesDe", Timestamp.from(limit))
				.addValue("quantidadeMaxima", maximumResults);

		String sql = """
				SELECT
				    stf.id id,
				    stf.provider provider,
				    stf.bucket bucket,
				    stf.object_key objectKey,
				    stf.url url,
				    stf.visibility visibility,
				    stf.original_name originalName,
				    stf.content_type contentType,
				    stf.size_bytes sizeBytes,
				    stf.sha256 sha256,
				    stf.uploaded_by uploadedBy,
				    stf.status status,
				    stf.created_at createdAt
				FROM stored_file stf
				WHERE stf.status = :estadoPendente
				  AND stf.created_at < :criadoAntesDe
				ORDER BY stf.created_at, stf.id
				LIMIT :quantidadeMaxima
				""";

		return namedParameterJdbcTemplate.query(sql, params, new BeanPropertyRowMapper<>(StoredFileDto.class));
	}

	@Override
	public long countPendingUploadedSince(UUID uploaderId, Instant since) {

		String estadoPendente = StoredFileStatus.PENDING.name();

		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("estadoPendente", estadoPendente)
				.addValue("enviadoPor", uploaderId)
				.addValue("criadoDesde", Timestamp.from(since));

		String sql = """
				SELECT COUNT(*)
				FROM stored_file stf
				WHERE stf.uploaded_by = :enviadoPor
				  AND stf.status = :estadoPendente
				  AND stf.created_at >= :criadoDesde
				""";

		return namedParameterJdbcTemplate.queryForObject(sql, params, Long.class);
	}

}
