package com.br.backend.viamedia.payment.service;

import com.br.backend.viamedia.identity.enums.UserRole;
import com.br.backend.viamedia.payment.repository.PayoutRequestRepository;
import com.br.backend.viamedia.security.authentication.AuthenticatedUser;
import com.br.backend.viamedia.storage.service.SharedFileAccess;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * Ficheiros dos pagamentos da agência partilhados com quem os tem de ver (T-02.10): o administrador da agência abre os
 * recibos que os participantes lhe emitiram e os comprovativos das campanhas pagas por ela, das prestações à Via Media e
 * das faturas do plano; o participante abre o comprovativo do pagamento que recebeu.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 24/12/2026
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AgencyPaymentFileAccess implements SharedFileAccess {

	private final PayoutRequestRepository payouts;

	@Override
	public boolean isSharedWith(UUID fileId, AuthenticatedUser reader) {
		if (reader.organizationId() == null) {
			return false;
		}
		return payouts.isPaymentFileSharedWith(fileId, reader.organizationId(), reader.roles().contains(UserRole.AGENCY_ADMIN));
	}

}
