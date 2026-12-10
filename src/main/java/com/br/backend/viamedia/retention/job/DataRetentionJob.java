package com.br.backend.viamedia.retention.job;

import com.br.backend.viamedia.retention.dto.RetentionReportDto;
import com.br.backend.viamedia.retention.service.DataRetentionService;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Corre a limpeza RGPD (PA-12) uma vez por dia, de madrugada (hora de Lisboa). Desliga-se com
 * {@code via-media.retention.enabled=false} (por exemplo, nos testes).
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 10/12/2026
 */
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "via-media.retention", name = "enabled", havingValue = "true")
public class DataRetentionJob {

	private static final Logger LOGGER = LoggerFactory.getLogger(DataRetentionJob.class);

	private final DataRetentionService retention;

	@Scheduled(cron = "${via-media.retention.cron}", zone = "Europe/Lisbon")
	public void run() {
		RetentionReportDto report = retention.purge();
		LOGGER.info("Limpeza RGPD: {} pontos de GPS, {} fotos e {} documentos de identificação apagados.",
				report.gpsPoints(), report.photos(), report.identityDocuments());
	}

}
