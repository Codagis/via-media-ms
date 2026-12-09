package com.br.backend.viamedia.storage;

import com.br.backend.viamedia.commons.exception.DomainRuleViolationException;
import com.br.backend.viamedia.storage.config.StorageProperties;
import com.br.backend.viamedia.storage.enums.FileFormat;
import com.br.backend.viamedia.storage.enums.StorageProvider;
import com.br.backend.viamedia.storage.s3.ObjectStorageClient;
import com.br.backend.viamedia.storage.s3.StorageUnavailableException;
import org.junit.jupiter.api.Test;
import org.springframework.util.unit.DataSize;

import java.nio.charset.StandardCharsets;
import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Testes dos formatos aceites (extensão, tipo declarado e assinatura do conteúdo) e do cliente de armazenamento
 * sem configuração.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 08/12/2026
 */
class FileFormatTests {

	@Test
	void declaredFormatNeedsMatchingExtensionAndContentType() {
		assertThat(FileFormat.declared("Comprovativo.PDF", "application/pdf")).isEqualTo(FileFormat.PDF);
		assertThat(FileFormat.declared("foto.jpeg", "IMAGE/JPEG")).isEqualTo(FileFormat.JPEG);
		assertThat(FileFormat.declared("foto.heif", "image/heic")).isEqualTo(FileFormat.HEIC);
		assertThatThrownBy(() -> FileFormat.declared("foto.gif", "image/gif")).isInstanceOf(DomainRuleViolationException.class);
		assertThatThrownBy(() -> FileFormat.declared("sem-extensao", "application/pdf")).isInstanceOf(DomainRuleViolationException.class);
		assertThatThrownBy(() -> FileFormat.declared("foto.png", "image/jpeg")).isInstanceOf(DomainRuleViolationException.class);
	}

	@Test
	void realFormatIsDetectedFromTheFirstBytes() {
		assertThat(FileFormat.detect("%PDF-1.4".getBytes(StandardCharsets.US_ASCII))).contains(FileFormat.PDF);
		assertThat(FileFormat.detect(new byte[] { (byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0 })).contains(FileFormat.JPEG);
		assertThat(FileFormat.detect(new byte[] { (byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n', 0 })).contains(FileFormat.PNG);
		assertThat(FileFormat.detect(isoFile("heic"))).contains(FileFormat.HEIC);
		assertThat(FileFormat.detect(isoFile("mif1"))).contains(FileFormat.HEIC);
		assertThat(FileFormat.detect(isoFile("mp42"))).isEmpty();
		assertThat(FileFormat.detect(new byte[] { 'M', 'Z' })).isEmpty();
		assertThat(FileFormat.detect(new byte[0])).isEmpty();
	}

	@Test
	void unconfiguredStorageRefusesOperations() {
		StorageProperties empty = new StorageProperties(StorageProvider.CLOUDFLARE_R2, "", "auto", "", "", "", "", "", Duration.ofMinutes(10),
				Duration.ofMinutes(5), DataSize.ofMegabytes(20), 100, 20, Duration.ofHours(24));
		ObjectStorageClient client = new ObjectStorageClient(empty);
		assertThat(empty.configured()).isFalse();
		assertThatThrownBy(() -> client.presignUpload("bucket", "key", "application/pdf", 10, Duration.ofMinutes(1)))
				.isInstanceOf(StorageUnavailableException.class);
	}

	private static byte[] isoFile(String brand) {
		return ("\0\0\0\u0018ftyp" + brand + "\0\0\0\0").getBytes(StandardCharsets.ISO_8859_1);
	}

}
