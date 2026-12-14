package com.br.backend.viamedia.identity.dto;

import com.br.backend.viamedia.identity.enums.UserRole;
import com.br.backend.viamedia.identity.enums.UserStatus;
import lombok.Data;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Linha da lista de pessoas da empresa (T-01.06): identificação, níveis de acesso, estado e o último login (vazio
 * enquanto a pessoa convidada ainda não entrou). Preenchido pelo {@code BeanPropertyRowMapper} a partir dos aliases da
 * consulta.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 14/12/2026
 */
@Data
public class CompanyMemberDto {

	private UUID id;

	private String name;

	private String email;

	private List<UserRole> roles;

	private UserStatus status;

	private Instant lastLoginAt;

	private Instant createdAt;

}
