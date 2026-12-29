package com.br.backend.viamedia.payment.repository;

import com.br.backend.viamedia.payment.entity.PaymentBatch;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

/**
 * Repositório dos lotes de transferências SEPA. As transferências gravam-se em cascata com o lote.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 24/12/2026
 */
public interface PaymentBatchRepository extends JpaRepository<PaymentBatch, UUID> {
}
