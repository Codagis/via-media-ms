package com.br.backend.viamedia.retention.repository;

import com.br.backend.viamedia.retention.dto.RetainedFileDto;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

/**
 * Consultas da limpeza RGPD (PA-12), em lotes para as transações ficarem curtas.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 10/12/2026
 */
public interface DataRetentionRepository {

	int deleteGpsPoints(LocalDate campaignsEndedBefore, int batchSize);

	List<RetainedFileDto> findExpiredPhotos(LocalDate campaignsEndedBefore, int batchSize);

	List<RetainedFileDto> findExpiredIdentityDocuments(Instant closedBefore, int batchSize);

	void deletePhotos(Collection<UUID> photoIds);

	void deleteDocuments(Collection<UUID> documentIds);

	void deleteStoredFiles(Collection<UUID> fileIds);

}
