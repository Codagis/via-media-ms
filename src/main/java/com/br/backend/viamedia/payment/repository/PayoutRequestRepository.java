package com.br.backend.viamedia.payment.repository;

import com.br.backend.viamedia.payment.entity.PayoutRequest;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

/**
 * Repositório dos pedidos de pagamento dos participantes. A escrita usa a entidade {@link PayoutRequest} (carros e linha
 * do tempo gravam-se em cascata); as consultas de leitura estão em {@link PayoutRequestCustomRepository}, com SQL nativo
 * em {@link PayoutRequestRepositoryImpl}.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 24/12/2026
 */
public interface PayoutRequestRepository extends JpaRepository<PayoutRequest, UUID>, PayoutRequestCustomRepository {
}
