package com.br.backend.viamedia.storage.repository;

import com.br.backend.viamedia.storage.entity.StoredFile;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

/**
 * Escrita dos ficheiros guardados ({@code stored_file}); as consultas ficam em {@link StoredFileCustomRepository}.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 08/12/2026
 */
public interface StoredFileRepository extends JpaRepository<StoredFile, UUID>, StoredFileCustomRepository {

}
