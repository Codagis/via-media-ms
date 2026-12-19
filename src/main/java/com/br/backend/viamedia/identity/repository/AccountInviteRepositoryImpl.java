package com.br.backend.viamedia.identity.repository;

import com.br.backend.viamedia.identity.dto.InstallerInviteDto;
import com.br.backend.viamedia.identity.enums.AccountInviteKind;
import com.br.backend.viamedia.identity.enums.AccountInviteStatus;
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
 * Consultas nativas dos convites de ativação: pelo resumo SHA-256 do token (o token nunca é guardado) e os convites
 * por aceitar dos instaladores de uma empresa de publicidade (T-02.06).
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 09/12/2026
 */
@Repository
@RequiredArgsConstructor
public class AccountInviteRepositoryImpl implements AccountInviteCustomRepository {

	private final NamedParameterJdbcTemplate namedParameterJdbcTemplate;

	@Override
	public Optional<UUID> findIdByTokenHash(String tokenHash) {

		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("tokenHash", tokenHash);

		String sql = """
				SELECT aci.id
				FROM account_invite aci
				WHERE aci.token_hash = :tokenHash
				""";

		return namedParameterJdbcTemplate.queryForList(sql, params, UUID.class).stream().findFirst();
	}

	@Override
	public List<InstallerInviteDto> findPendingInstallerInvites(UUID agencyOrgId) {
		return pendingInstallerInvites(agencyOrgId, null);
	}

	@Override
	public Optional<InstallerInviteDto> findPendingInstallerInvite(UUID agencyOrgId, UUID inviteId) {
		return pendingInstallerInvites(agencyOrgId, inviteId).stream().findFirst();
	}

	@Override
	public boolean existsPendingInstallerInvite(UUID agencyOrgId, String taxNumber) {

		String convitePendente = AccountInviteStatus.PENDING.name();
		String conviteInstalador = AccountInviteKind.INSTALLER.name();

		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("convitePendente", convitePendente)
				.addValue("conviteInstalador", conviteInstalador)
				.addValue("agenciaId", agencyOrgId)
				.addValue("nif", taxNumber);

		String sql = """
				SELECT EXISTS (
				    SELECT 1
				    FROM account_invite aci
				    WHERE aci.kind = :conviteInstalador
				      AND aci.status = :convitePendente
				      AND aci.expires_at > now()
				      AND aci.agency_org_id = :agenciaId
				      AND aci.nif = :nif
				)
				""";

		return Boolean.TRUE.equals(namedParameterJdbcTemplate.queryForObject(sql, params, Boolean.class));
	}

	private List<InstallerInviteDto> pendingInstallerInvites(UUID agencyOrgId, UUID inviteId) {

		String convitePendente = AccountInviteStatus.PENDING.name();
		String conviteInstalador = AccountInviteKind.INSTALLER.name();

		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("convitePendente", convitePendente)
				.addValue("conviteInstalador", conviteInstalador)
				.addValue("agenciaId", agencyOrgId)
				.addValue("conviteId", inviteId, Types.OTHER);

		String sql = """
				SELECT
				    aci.id id,
				    aci.company_name companyName,
				    aci.nif nif,
				    aci.name name,
				    aci.email email,
				    aci.phone phone,
				    aci.expires_at expiresAt,
				    usr.name createdByName,
				    aci.created_at createdAt
				FROM account_invite aci
				JOIN "user" usr ON usr.id = aci.created_by
				WHERE aci.kind = :conviteInstalador
				  AND aci.status = :convitePendente
				  AND aci.expires_at > now()
				  AND aci.agency_org_id = :agenciaId
				  AND (CAST(:conviteId AS uuid) IS NULL OR aci.id = :conviteId)
				ORDER BY aci.created_at DESC, aci.id
				""";

		return namedParameterJdbcTemplate.query(sql, params, new BeanPropertyRowMapper<>(InstallerInviteDto.class));
	}

}
