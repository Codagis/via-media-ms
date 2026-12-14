package com.br.backend.viamedia.document.repository;

import com.br.backend.viamedia.document.entity.PlatformDocument;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

/**
 * Repositório dos documentos enviados pelas contas. As consultas de leitura estão em
 * {@link PlatformDocumentCustomRepository}, implementadas com SQL nativo em {@link PlatformDocumentRepositoryImpl}.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 10/12/2026
 */
public interface PlatformDocumentRepository extends JpaRepository<PlatformDocument, UUID>, PlatformDocumentCustomRepository {
}
