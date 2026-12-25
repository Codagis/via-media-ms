package com.br.backend.viamedia.payment.repository;

import com.br.backend.viamedia.payment.entity.Receivable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

/**
 * Repositório dos pagamentos entre empresas. A escrita usa a entidade {@link Receivable}; as consultas de leitura estão
 * em {@link ReceivableCustomRepository}, com SQL nativo em {@link ReceivableRepositoryImpl}.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 24/12/2026
 */
public interface ReceivableRepository extends JpaRepository<Receivable, UUID>, ReceivableCustomRepository {
}
