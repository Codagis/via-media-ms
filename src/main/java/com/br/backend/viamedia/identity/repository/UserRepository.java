package com.br.backend.viamedia.identity.repository;

import com.br.backend.viamedia.commons.exception.ResourceNotFoundException;
import com.br.backend.viamedia.identity.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

/**
 * Repositório das pessoas. A escrita usa a entidade {@link User} (validações e auditoria); as consultas
 * de leitura estão em {@link UserCustomRepository}, implementadas com SQL nativo em
 * {@link UserRepositoryImpl}.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
public interface UserRepository extends JpaRepository<User, UUID>, UserCustomRepository {

	default User getRequired(UUID id) {
		return findById(id).orElseThrow(() -> new ResourceNotFoundException("Pessoa não encontrada."));
	}

}
