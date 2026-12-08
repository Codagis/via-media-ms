package com.br.backend.viamedia.storage.repository;

import com.br.backend.viamedia.storage.dto.StoredFileDto;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Consultas aos ficheiros guardados, devolvidas como {@link StoredFileDto}.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 08/12/2026
 */
public interface StoredFileCustomRepository {

	Optional<StoredFileDto> findDetails(UUID fileId);

	List<StoredFileDto> findDetails(Collection<UUID> fileIds);

	List<StoredFileDto> findPendingCreatedBefore(Instant limit, int maximumResults);

	long countPendingUploadedSince(UUID uploaderId, Instant since);

}
