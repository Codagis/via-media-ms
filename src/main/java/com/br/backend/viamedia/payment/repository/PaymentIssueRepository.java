package com.br.backend.viamedia.payment.repository;

import com.br.backend.viamedia.payment.entity.PaymentIssue;
import com.br.backend.viamedia.payment.enums.IssueKind;
import com.br.backend.viamedia.payment.enums.IssueStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

/**
 * Repositório dos problemas de pagamento. A escrita usa a entidade {@link PaymentIssue} (as mensagens gravam-se em
 * cascata); as consultas de leitura estão em {@link PaymentIssueCustomRepository}, com SQL nativo em
 * {@link PaymentIssueRepositoryImpl}.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 11/12/2026
 */
public interface PaymentIssueRepository extends JpaRepository<PaymentIssue, UUID>, PaymentIssueCustomRepository {

	Optional<PaymentIssue> findFirstByKindAndTargetIdOrderByCreatedAtDesc(IssueKind kind, UUID targetId);

	boolean existsByKindAndTargetIdAndStatusNot(IssueKind kind, UUID targetId, IssueStatus status);

}
