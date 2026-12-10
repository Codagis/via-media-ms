package com.br.backend.viamedia.notification.repository;

import com.br.backend.viamedia.notification.dto.NotificationDto;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

/**
 * Consultas da caixa de notificações em SQL nativo com {@link NamedParameterJdbcTemplate}. Cada coluna tem um alias com
 * o nome da propriedade do DTO, que o {@link BeanPropertyRowMapper} preenche. Marcar todas como lidas é um só
 * {@code UPDATE}, que a auditoria automática regista linha a linha.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 10/12/2026
 */
@Repository
@RequiredArgsConstructor
public class NotificationRepositoryImpl implements NotificationCustomRepository {

	private final NamedParameterJdbcTemplate namedParameterJdbcTemplate;

	@Override
	public Page<NotificationDto> findInbox(UUID userId, boolean unreadOnly, Pageable pageable) {

		int quantidadeMaxima = pageable.getPageSize();
		long linhasIgnoradas = pageable.getOffset();

		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("userId", userId)
				.addValue("apenasNaoLidas", unreadOnly)
				.addValue("quantidadeMaxima", quantidadeMaxima)
				.addValue("linhasIgnoradas", linhasIgnoradas);

		String filtros = """
				FROM notification ntf
				WHERE ntf.user_id = :userId
				  AND (NOT :apenasNaoLidas OR ntf.read_at IS NULL)
				""";

		String sql = """
				SELECT
				    ntf.id id,
				    ntf.created_at "at",
				    ntf.title title,
				    ntf.body body,
				    ntf.link link,
				    ntf.read_at IS NOT NULL "read"
				%s
				ORDER BY ntf.created_at DESC, ntf.id DESC
				LIMIT :quantidadeMaxima OFFSET :linhasIgnoradas
				""".formatted(filtros);

		String sqlTotal = """
				SELECT COUNT(*)
				%s
				""".formatted(filtros);

		List<NotificationDto> pagina = namedParameterJdbcTemplate.query(sql, params, new BeanPropertyRowMapper<>(NotificationDto.class));
		Long total = namedParameterJdbcTemplate.queryForObject(sqlTotal, params, Long.class);
		return new PageImpl<>(pagina, pageable, total);
	}

	@Override
	public long countUnread(UUID userId) {

		MapSqlParameterSource params = new MapSqlParameterSource().addValue("userId", userId);

		String sql = """
				SELECT COUNT(*)
				FROM notification ntf
				WHERE ntf.user_id = :userId
				  AND ntf.read_at IS NULL
				""";

		return namedParameterJdbcTemplate.queryForObject(sql, params, Long.class);
	}

	@Override
	public int markAllRead(UUID userId) {

		MapSqlParameterSource params = new MapSqlParameterSource().addValue("userId", userId);

		String sql = """
				UPDATE notification
				SET read_at = now(),
				    updated_at = now(),
				    version = version + 1
				WHERE user_id = :userId
				  AND read_at IS NULL
				""";

		return namedParameterJdbcTemplate.update(sql, params);
	}

	@Override
	public boolean hasPushDevice(UUID userId) {

		MapSqlParameterSource params = new MapSqlParameterSource().addValue("userId", userId);

		String sql = """
				SELECT EXISTS (
				    SELECT 1
				    FROM push_device dev
				    WHERE dev.user_id = :userId
				)
				""";

		return Boolean.TRUE.equals(namedParameterJdbcTemplate.queryForObject(sql, params, Boolean.class));
	}

}
