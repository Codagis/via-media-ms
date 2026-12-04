package com.br.backend.viamedia.identity.dto;

import com.br.backend.viamedia.identity.enums.UserRole;
import com.br.backend.viamedia.identity.enums.UserStatus;
import jakarta.validation.constraints.Size;

import java.util.UUID;

/**
 * Filtros opcionais da listagem de pessoas: conta, estado, nível de acesso e texto a procurar no nome ou no e-mail.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
public record UserSearchFilter(UUID organizationId, UserStatus status, UserRole role, @Size(max = 100) String text) {

}
