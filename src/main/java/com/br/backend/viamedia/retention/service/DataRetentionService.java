package com.br.backend.viamedia.retention.service;

import com.br.backend.viamedia.retention.config.RetentionProperties;
import com.br.backend.viamedia.retention.dto.RetainedFileDto;
import com.br.backend.viamedia.retention.dto.RetentionReportDto;
import com.br.backend.viamedia.retention.repository.DataRetentionRepository;
import com.br.backend.viamedia.storage.service.FileStorageService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/**
 * Limpeza RGPD (PA-12, US-22.04), sem volta atrás:
 * <ul>
 *   <li>pontos de GPS detalhados 90 dias após o fim da campanha (os km por dia e por concelho ficam);</li>
 *   <li>fotos da instalação e da remoção 1 ano após o fim da campanha (as de danos registados e as de pagamento
 *   ficam);</li>
 *   <li>Cartão de Cidadão e documento do gerente 1 ano após o encerramento da conta; nas contas ativas ficam;</li>
 *   <li>o certificado de matrícula, a certidão permanente e os dados fiscais ficam sempre.</li>
 * </ul>
 * Cada lote apaga os registos e os ficheiros na base de dados numa transação; os objetos no armazenamento são apagados
 * depois (um objeto que falhe fica órfão no armazenamento e é registado no log).
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 10/12/2026
 */
@Service
@RequiredArgsConstructor
public class DataRetentionService {

	private static final ZoneId LISBON = ZoneId.of("Europe/Lisbon");

	private final DataRetentionRepository retention;

	private final FileStorageService storage;

	private final RetentionProperties properties;

	private final TransactionTemplate transactions;

	public RetentionReportDto purge() {
		Instant now = Instant.now();
		LocalDate today = LocalDate.ofInstant(now, LISBON);
		LocalDate gpsLimit = today.minusDays(properties.gpsPoints().toDays());
		LocalDate photoLimit = today.minusDays(properties.photos().toDays());
		Instant documentLimit = now.minus(properties.identityDocuments());
		return new RetentionReportDto(
				purgeGpsPoints(gpsLimit),
				purgeFiles(() -> retention.findExpiredPhotos(photoLimit, properties.batchSize()), retention::deletePhotos),
				purgeFiles(() -> retention.findExpiredIdentityDocuments(documentLimit, properties.batchSize()), retention::deleteDocuments));
	}

	private long purgeGpsPoints(LocalDate campaignsEndedBefore) {
		long total = 0;
		int deleted = properties.batchSize();
		while (deleted == properties.batchSize()) {
			deleted = transactions.execute(status -> retention.deleteGpsPoints(campaignsEndedBefore, properties.batchSize()));
			total += deleted;
		}
		return total;
	}

	private long purgeFiles(Supplier<List<RetainedFileDto>> expired, Consumer<Set<UUID>> deleteOwners) {
		long total = 0;
		List<RetainedFileDto> batch = transactions.execute(status -> deleteBatch(expired, deleteOwners));
		while (!batch.isEmpty()) {
			batch.forEach(file -> storage.discard(file.getBucket(), file.getObjectKey()));
			total += batch.stream().map(RetainedFileDto::getOwnerId).distinct().count();
			batch = transactions.execute(status -> deleteBatch(expired, deleteOwners));
		}
		return total;
	}

	private List<RetainedFileDto> deleteBatch(Supplier<List<RetainedFileDto>> expired, Consumer<Set<UUID>> deleteOwners) {
		List<RetainedFileDto> batch = expired.get();
		if (batch.isEmpty()) {
			return batch;
		}
		deleteOwners.accept(batch.stream().map(RetainedFileDto::getOwnerId).collect(Collectors.toSet()));
		retention.deleteStoredFiles(batch.stream().map(RetainedFileDto::getFileId).collect(Collectors.toSet()));
		return batch;
	}

}
