package com.br.backend.viamedia.storage.service;

import com.br.backend.viamedia.commons.validation.DomainGuard;
import com.br.backend.viamedia.security.authentication.AuthenticatedUser;
import com.br.backend.viamedia.storage.config.StorageProperties;
import com.br.backend.viamedia.storage.dto.DownloadUrlDto;
import com.br.backend.viamedia.storage.dto.FileDto;
import com.br.backend.viamedia.storage.dto.StoredFileDto;
import com.br.backend.viamedia.storage.repository.StoredFileRepository;
import com.br.backend.viamedia.storage.s3.ObjectStorageClient;
import com.br.backend.viamedia.storage.s3.PresignedRequest;
import com.br.backend.viamedia.storage.s3.StorageUnavailableException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * Leitura de ficheiros: dados, link assinado e temporário e transferência de vários ficheiros num ZIP. Um ficheiro
 * pendente é confirmado na primeira leitura ({@link FileConfirmationService}). Cada ficheiro é lido por quem o enviou,
 * pela equipa da Via Media e por quem um módulo o partilha ({@link SharedFileAccess}, por exemplo os anexos dos
 * problemas com pagamentos). As telas com regras próprias (por exemplo, as fotos para a marca) verificam o próprio
 * acesso e usam {@link #downloadUrl(StoredFileDto)} e {@link #writeArchive(List, OutputStream)}. Quem não pode ler um
 * ficheiro recebe "não encontrado".
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 08/12/2026
 */
@Service
@RequiredArgsConstructor
public class FileAccessService {

	private static final String EXTENSION_SEPARATOR = ".";

	private final StorageProperties properties;

	private final ObjectStorageClient storage;

	private final StoredFileRepository files;

	private final FileConfirmationService confirmation;

	private final List<SharedFileAccess> sharedAccesses;

	public FileDto describe(UUID fileId, AuthenticatedUser reader) {
		return FileDto.of(readable(fileId, reader));
	}

	public DownloadUrlDto downloadUrl(UUID fileId, AuthenticatedUser reader) {
		return downloadUrl(readable(fileId, reader));
	}

	public DownloadUrlDto downloadUrl(StoredFileDto file) {
		PresignedRequest download = storage.presignDownload(file.getBucket(), file.getObjectKey(), file.getOriginalName(),
				properties.downloadUrlLifespan());
		return new DownloadUrlDto(download.url(), download.expiresAt());
	}

	public List<StoredFileDto> readableForArchive(List<UUID> fileIds, AuthenticatedUser reader) {
		Set<UUID> distinct = new LinkedHashSet<>(fileIds);
		DomainGuard.require(!distinct.isEmpty(), "Escolha pelo menos um ficheiro.");
		DomainGuard.require(distinct.size() <= properties.maximumArchiveFiles(),
				"Um ZIP pode ter no máximo " + properties.maximumArchiveFiles() + " ficheiros.");
		List<StoredFileDto> found = files.findDetails(distinct);
		boolean allReadable = found.size() == distinct.size() && found.stream().allMatch(file -> canRead(file, reader));
		DomainGuard.require(allReadable, "Há ficheiros que não existem ou a que não tem acesso.");
		return found.stream().map(file -> confirmation.ready(file.getId())).toList();
	}

	public void writeArchive(List<StoredFileDto> archived, OutputStream output) {
		Map<String, Integer> usedNames = new HashMap<>();
		try (ZipOutputStream zip = new ZipOutputStream(output)) {
			for (StoredFileDto file : archived) {
				zip.putNextEntry(new ZipEntry(uniqueName(file.getOriginalName(), usedNames)));
				copy(file, zip);
				zip.closeEntry();
			}
		}
		catch (IOException exception) {
			throw new UncheckedIOException("Não foi possível escrever o ZIP.", exception);
		}
	}

	private StoredFileDto readable(UUID fileId, AuthenticatedUser reader) {
		StoredFileDto file = files.findDetails(fileId).filter(candidate -> canRead(candidate, reader)).orElseThrow(FileStorageService::notFound);
		return confirmation.ready(file.getId());
	}

	private void copy(StoredFileDto file, ZipOutputStream zip) throws IOException {
		try (InputStream content = storage.open(file.getBucket(), file.getObjectKey())) {
			content.transferTo(zip);
		}
		catch (StorageUnavailableException exception) {
			throw new IOException("Falhou a leitura de um ficheiro do ZIP.", exception);
		}
	}

	private boolean canRead(StoredFileDto file, AuthenticatedUser reader) {
		return reader.id().equals(file.getUploadedBy()) || reader.isPlatformStaff() || isSharedWith(file, reader);
	}

	private boolean isSharedWith(StoredFileDto file, AuthenticatedUser reader) {
		return sharedAccesses.stream().anyMatch(access -> access.isSharedWith(file.getId(), reader));
	}

	private static String uniqueName(String originalName, Map<String, Integer> usedNames) {
		int occurrence = usedNames.merge(originalName, 1, Integer::sum);
		if (occurrence == 1) {
			return originalName;
		}
		int dot = originalName.lastIndexOf(EXTENSION_SEPARATOR);
		if (dot <= 0) {
			return originalName + " (" + occurrence + ")";
		}
		return originalName.substring(0, dot) + " (" + occurrence + ")" + originalName.substring(dot);
	}

}
