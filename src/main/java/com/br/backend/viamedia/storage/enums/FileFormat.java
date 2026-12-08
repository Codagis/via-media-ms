package com.br.backend.viamedia.storage.enums;

import com.br.backend.viamedia.commons.enums.DomainEnum;
import com.br.backend.viamedia.commons.exception.DomainRuleViolationException;
import com.br.backend.viamedia.commons.validation.DomainGuard;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

/**
 * Formatos de ficheiro aceites pela plataforma (PDF, JPG, PNG e HEIC), com o tipo MIME, as extensões, a assinatura
 * dos primeiros bytes que prova o formato real e se a API consegue gerar uma cópia da imagem sem metadados
 * pessoais (GPS, aparelho).
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 08/12/2026
 */
@Getter
@RequiredArgsConstructor
public enum FileFormat implements DomainEnum {

	PDF("PDF", "Documento PDF.", "application/pdf", "pdf", Set.of("pdf"), false),

	JPEG("JPG", "Imagem JPEG.", "image/jpeg", "jpg", Set.of("jpg", "jpeg"), true),

	PNG("PNG", "Imagem PNG.", "image/png", "png", Set.of("png"), true),

	HEIC("HEIC", "Imagem HEIC/HEIF dos telemóveis.", "image/heic", "heic", Set.of("heic", "heif"), false);

	private static final byte[] PDF_SIGNATURE = "%PDF-".getBytes(StandardCharsets.US_ASCII);

	private static final byte[] JPEG_SIGNATURE = { (byte) 0xFF, (byte) 0xD8, (byte) 0xFF };

	private static final byte[] PNG_SIGNATURE = { (byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n' };

	private static final byte[] ISO_BOX_TYPE = "ftyp".getBytes(StandardCharsets.US_ASCII);

	private static final int ISO_BOX_TYPE_OFFSET = 4;

	private static final int ISO_BRAND_OFFSET = 8;

	private static final int ISO_BRAND_LENGTH = 4;

	private static final Set<String> HEIF_BRANDS = Set.of("heic", "heix", "hevc", "hevx", "heim", "heis", "mif1", "msf1");

	private static final Set<String> HEIF_CONTENT_TYPES = Set.of("image/heic", "image/heif");

	private final String label;

	private final String description;

	private final String contentType;

	private final String extension;

	private final Set<String> acceptedExtensions;

	private final boolean sanitizable;

	public static FileFormat declared(String fileName, String contentType) {
		FileFormat format = byExtension(fileName)
				.orElseThrow(() -> new DomainRuleViolationException(unsupportedMessage()));
		DomainGuard.require(format.accepts(contentType), "O tipo do ficheiro não corresponde à extensão.");
		return format;
	}

	public static Optional<FileFormat> byExtension(String fileName) {
		String extension = extensionOf(fileName);
		return Arrays.stream(values()).filter(format -> format.acceptedExtensions.contains(extension)).findFirst();
	}

	public static Optional<FileFormat> detect(byte[] content) {
		return Arrays.stream(values()).filter(format -> format.signatureMatches(content)).findFirst();
	}

	public static String unsupportedMessage() {
		return "Formato não aceite. Envie PDF, JPG, PNG ou HEIC.";
	}

	public boolean accepts(String declaredContentType) {
		String normalized = Optional.ofNullable(declaredContentType).map(type -> type.strip().toLowerCase(Locale.ROOT)).orElse("");
		if (this == HEIC) {
			return HEIF_CONTENT_TYPES.contains(normalized);
		}
		return contentType.equals(normalized);
	}

	public boolean isImage() {
		return this != PDF;
	}

	private boolean signatureMatches(byte[] content) {
		return switch (this) {
			case PDF -> startsWith(content, PDF_SIGNATURE, 0);
			case JPEG -> startsWith(content, JPEG_SIGNATURE, 0);
			case PNG -> startsWith(content, PNG_SIGNATURE, 0);
			case HEIC -> startsWith(content, ISO_BOX_TYPE, ISO_BOX_TYPE_OFFSET) && HEIF_BRANDS.contains(brandOf(content));
		};
	}

	private static String brandOf(byte[] content) {
		if (content.length < ISO_BRAND_OFFSET + ISO_BRAND_LENGTH) {
			return "";
		}
		return new String(content, ISO_BRAND_OFFSET, ISO_BRAND_LENGTH, StandardCharsets.US_ASCII);
	}

	private static boolean startsWith(byte[] content, byte[] signature, int offset) {
		if (content.length < offset + signature.length) {
			return false;
		}
		return Arrays.equals(content, offset, offset + signature.length, signature, 0, signature.length);
	}

	private static String extensionOf(String fileName) {
		String name = Optional.ofNullable(fileName).orElse("");
		int dot = name.lastIndexOf('.');
		if (dot < 0) {
			return "";
		}
		return name.substring(dot + 1).toLowerCase(Locale.ROOT);
	}

}
