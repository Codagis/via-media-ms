package com.br.backend.viamedia.payment.job;

import com.br.backend.viamedia.payment.service.AgencyPayableService;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Tarefa diária dos pagamentos da agência (PA-05, PA-06): cria as prestações à Via Media e as faturas do plano das
 * campanhas que ficaram ativas e envia os lembretes (2 dias antes, no dia e em atraso).
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 24/12/2026
 */
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "via-media.agency-payables", name = "enabled", havingValue = "true")
public class AgencyPayablesJob {

	private static final Logger LOGGER = LoggerFactory.getLogger(AgencyPayablesJob.class);

	private final AgencyPayableService payables;

	@Scheduled(cron = "${via-media.agency-payables.cron}", zone = "Europe/Lisbon")
	public void run() {
		LOGGER.info("Pagamentos da agência: {} campanhas cobradas, {} lembretes enviados.", payables.generate(), payables.remind());
	}

}
