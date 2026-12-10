package com.br.backend.viamedia.moderation.repository;

import com.br.backend.viamedia.moderation.dto.AccountAlertRowDto;
import com.br.backend.viamedia.moderation.dto.HistoryEntryDto;
import com.br.backend.viamedia.moderation.dto.PendingPaymentsDto;
import com.br.backend.viamedia.payment.enums.PayoutStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Consultas nativas da página da conta bloqueada. Os alertas vêm sempre filtrados pela pessoa, para ninguém ler os
 * avisos de outra.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 10/12/2026
 */
@Repository
@RequiredArgsConstructor
public class AccountAlertRepositoryImpl implements AccountAlertCustomRepository {

	private static final String SELECT_ROWS = """
			SELECT
			    alr.id id,
			    alr.user_id userId,
			    usr.name userName,
			    usr.email userEmail,
			    org.name orgName,
			    org.type orgType,
			    alr.kind kind,
			    alr.reason reason,
			    alr.message message,
			    alr.deadline deadline,
			    alr.created_at sentAt,
			    snd.name sentBy,
			    alr.seen_at seenAt,
			    alr.active active,
			    alr.closed_note closedNote,
			    alr.closed_at closedAt,
			    alr.appeal_text appealText,
			    alr.appeal_submitted_at appealAt,
			    alr.appeal_status appealStatus,
			    alr.appeal_answer appealAnswer,
			    alr.appeal_decided_at appealDecidedAt,
			    dcd.name appealDecidedBy
			FROM account_alert alr
			INNER JOIN "user" usr ON usr.id = alr.user_id
			INNER JOIN organization org ON org.id = usr.organization_id
			INNER JOIN "user" snd ON snd.id = alr.sent_by
			LEFT JOIN "user" dcd ON dcd.id = alr.appeal_decided_by
			""";

	private final NamedParameterJdbcTemplate namedParameterJdbcTemplate;

	@Override
	public List<AccountAlertRowDto> findOfUser(UUID userId) {

		MapSqlParameterSource params = new MapSqlParameterSource();
		params.addValue("userId", userId);

		String sql = SELECT_ROWS + """
				WHERE alr.user_id = :userId
				ORDER BY alr.created_at DESC
				""";

		return namedParameterJdbcTemplate.query(sql, params, new BeanPropertyRowMapper<>(AccountAlertRowDto.class));
	}

	@Override
	public Optional<AccountAlertRowDto> findOfUser(UUID alertId, UUID userId) {

		MapSqlParameterSource params = new MapSqlParameterSource();
		params.addValue("alertId", alertId);
		params.addValue("userId", userId);

		String sql = SELECT_ROWS + """
				WHERE alr.id = :alertId
				  AND alr.user_id = :userId
				""";

		return namedParameterJdbcTemplate.query(sql, params, new BeanPropertyRowMapper<>(AccountAlertRowDto.class)).stream().findFirst();
	}

	@Override
	public Optional<String> findStatusReason(UUID userId) {

		MapSqlParameterSource params = new MapSqlParameterSource();
		params.addValue("userId", userId);

		String sql = """
				SELECT usr.status_reason
				FROM "user" usr
				WHERE usr.id = :userId
				  AND usr.status_reason IS NOT NULL
				""";

		return namedParameterJdbcTemplate.queryForList(sql, params, String.class).stream().findFirst();
	}

	@Override
	public PendingPaymentsDto findPendingPayments(UUID organizationId) {

		List<String> pagamentosFechados = List.of(PayoutStatus.PAID.name(), PayoutStatus.REJECTED.name());
		Integer semValor = 0;

		MapSqlParameterSource params = new MapSqlParameterSource();
		params.addValue("organizationId", organizationId);
		params.addValue("pagamentosFechados", pagamentosFechados);
		params.addValue("semValor", semValor);

		String sql = """
				SELECT
				    COUNT(pyr.id) count,
				    COALESCE(SUM(pyr.amount), :semValor) amount
				FROM payout_request pyr
				WHERE pyr.beneficiary_org_id = :organizationId
				  AND pyr.status NOT IN (:pagamentosFechados)
				""";

		return namedParameterJdbcTemplate.queryForObject(sql, params, new BeanPropertyRowMapper<>(PendingPaymentsDto.class));
	}

	@Override
	public List<HistoryEntryDto> findRecentNotifications(UUID userId, int limit) {

		String separadorTituloTexto = ": ";

		MapSqlParameterSource params = new MapSqlParameterSource();
		params.addValue("userId", userId);
		params.addValue("limit", limit);
		params.addValue("separadorTituloTexto", separadorTituloTexto);

		String sql = """
				SELECT
				    ntf.created_at at,
				    ntf.title || :separadorTituloTexto || ntf.body text
				FROM notification ntf
				WHERE ntf.user_id = :userId
				ORDER BY ntf.created_at DESC
				LIMIT :limit
				""";

		return namedParameterJdbcTemplate.query(sql, params, new BeanPropertyRowMapper<>(HistoryEntryDto.class));
	}

}
