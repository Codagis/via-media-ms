package com.br.backend.viamedia.payment.job;

import com.br.backend.viamedia.payment.service.AgencyReceivableService;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Passa a em atraso, uma vez por dia logo a seguir à meia-noite (hora de Lisboa), os pagamentos entre empresas com valor
 * indicado que ninguém pagou até à data (PA-08). Desliga-se com {@code via-media.receivables.enabled=false} (por
 * exemplo, nos testes).
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 24/12/2026
 */
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "via-media.receivables", name = "enabled", havingValue = "true")
public class ReceivableOverdueJob {

	private static final Logger LOGGER = LoggerFactory.getLogger(ReceivableOverdueJob.class);

	private final AgencyReceivableService receivables;

	@Scheduled(cron = "${via-media.receivables.overdue-cron}", zone = "Europe/Lisbon")
	public void run() {
		LOGGER.info("Pagamentos em atraso: {} passaram a OVERDUE.", receivables.markOverdue());
	}

}
