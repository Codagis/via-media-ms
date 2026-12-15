package com.br.backend.viamedia.audit.service;

import com.br.backend.viamedia.audit.entity.DomainEvent;
import com.br.backend.viamedia.audit.repository.DomainEventRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * Regista os eventos de negócio de uma campanha (cancelamento, carro retirado, ...), que aparecem na atividade do
 * painel. Corre na transação de quem chama: o evento só fica gravado se a alteração também ficar.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 15/12/2026
 */
@Service
@RequiredArgsConstructor
public class DomainEventService {

	private final DomainEventRepository events;

	@Transactional
	public void record(UUID campaignId, String type, String message) {
		events.save(new DomainEvent(campaignId, type, message, null));
	}

}
