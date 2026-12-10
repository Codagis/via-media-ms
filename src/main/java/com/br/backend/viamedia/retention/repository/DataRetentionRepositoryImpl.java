package com.br.backend.viamedia.retention.repository;

import com.br.backend.viamedia.document.enums.DocumentKind;
import com.br.backend.viamedia.document.enums.DocumentOwnerType;
import com.br.backend.viamedia.identity.enums.UserStatus;
import com.br.backend.viamedia.retention.dto.RetainedFileDto;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

/**
 * Consultas da limpeza RGPD em SQL nativo com {@link NamedParameterJdbcTemplate}. Os valores fixos são variáveis do
 * próprio método, passadas como parâmetros.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 10/12/2026
 */
@Repository
@RequiredArgsConstructor
public class DataRetentionRepositoryImpl implements DataRetentionRepository {

	private final NamedParameterJdbcTemplate namedParameterJdbcTemplate;

	@Override
	public int deleteGpsPoints(LocalDate campaignsEndedBefore, int batchSize) {

		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("campanhasTerminadasAntes", campaignsEndedBefore)
				.addValue("tamanhoLote", batchSize);

		String sql = """
				DELETE FROM gps_point
				WHERE id IN (
				    SELECT gps.id
				    FROM gps_point gps
				        JOIN campaign_vehicle cve ON cve.id = gps.campaign_vehicle_id
				        JOIN campaign cmp ON cmp.id = cve.campaign_id
				    WHERE cmp.ends_on < :campanhasTerminadasAntes
				    LIMIT :tamanhoLote
				)
				""";

		return namedParameterJdbcTemplate.update(sql, params);
	}

	@Override
	public List<RetainedFileDto> findExpiredPhotos(LocalDate campaignsEndedBefore, int batchSize) {

		List<String> fotosInstalacaoRemocao = List.of("PRE_INSTALL", "POST_INSTALL", "PRE_REMOVAL", "POST_REMOVAL");

		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("campanhasTerminadasAntes", campaignsEndedBefore)
				.addValue("fotosInstalacaoRemocao", fotosInstalacaoRemocao)
				.addValue("tamanhoLote", batchSize);

		String sql = """
				SELECT
				    pho.id ownerId,
				    fil.id fileId,
				    fil.bucket bucket,
				    fil.object_key objectKey
				FROM photo pho
				    JOIN campaign_vehicle cve ON cve.id = pho.campaign_vehicle_id
				    JOIN campaign cmp ON cmp.id = cve.campaign_id
				    JOIN stored_file fil ON fil.id = pho.file_id
				WHERE cmp.ends_on < :campanhasTerminadasAntes
				    AND pho.kind IN (:fotosInstalacaoRemocao)
				    AND NOT EXISTS (
				        SELECT 1
				        FROM damage_record dmg
				        WHERE dmg.photo_id = pho.id
				    )
				LIMIT :tamanhoLote
				""";

		return namedParameterJdbcTemplate.query(sql, params, new BeanPropertyRowMapper<>(RetainedFileDto.class));
	}

	@Override
	public List<RetainedFileDto> findExpiredIdentityDocuments(Instant closedBefore, int batchSize) {

		List<String> documentosIdentificacao = List.of(DocumentKind.CITIZEN_CARD.name(), DocumentKind.MANAGER_ID.name());
		String donoPessoa = DocumentOwnerType.USER.name();
		String donoOrganizacao = DocumentOwnerType.ORGANIZATION.name();
		String contaEncerrada = UserStatus.CLOSED.name();

		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("documentosIdentificacao", documentosIdentificacao)
				.addValue("donoPessoa", donoPessoa)
				.addValue("donoOrganizacao", donoOrganizacao)
				.addValue("contaEncerrada", contaEncerrada)
				.addValue("encerradasAntes", Timestamp.from(closedBefore))
				.addValue("tamanhoLote", batchSize);

		String sql = """
				WITH vencidos AS (
				    SELECT doc.id, doc.front_file_id, doc.back_file_id
				    FROM document doc
				    WHERE doc.kind IN (:documentosIdentificacao)
				        AND (
				            (doc.owner_type = :donoPessoa AND EXISTS (
				                SELECT 1
				                FROM "user" usr
				                WHERE usr.id = doc.owner_id
				                    AND usr.status = :contaEncerrada
				                    AND usr.closed_at < :encerradasAntes
				            ))
				            OR (doc.owner_type = :donoOrganizacao
				                AND EXISTS (
				                    SELECT 1
				                    FROM "user" usr
				                    WHERE usr.organization_id = doc.owner_id
				                )
				                AND NOT EXISTS (
				                    SELECT 1
				                    FROM "user" usr
				                    WHERE usr.organization_id = doc.owner_id
				                        AND (usr.status <> :contaEncerrada OR usr.closed_at >= :encerradasAntes)
				                ))
				        )
				    LIMIT :tamanhoLote
				)
				SELECT
				    ven.id ownerId,
				    fil.id fileId,
				    fil.bucket bucket,
				    fil.object_key objectKey
				FROM vencidos ven
				    JOIN stored_file fil ON fil.id IN (ven.front_file_id, ven.back_file_id)
				""";

		return namedParameterJdbcTemplate.query(sql, params, new BeanPropertyRowMapper<>(RetainedFileDto.class));
	}

	@Override
	public void deletePhotos(Collection<UUID> photoIds) {

		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("fotos", photoIds);

		String sql = """
				DELETE FROM photo
				WHERE id IN (:fotos)
				""";

		namedParameterJdbcTemplate.update(sql, params);
	}

	@Override
	public void deleteDocuments(Collection<UUID> documentIds) {

		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("documentos", documentIds);

		String sql = """
				DELETE FROM document
				WHERE id IN (:documentos)
				""";

		namedParameterJdbcTemplate.update(sql, params);
	}

	@Override
	public void deleteStoredFiles(Collection<UUID> fileIds) {

		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("ficheiros", fileIds);

		String sql = """
				DELETE FROM stored_file
				WHERE id IN (:ficheiros)
				""";

		namedParameterJdbcTemplate.update(sql, params);
	}

}
