package com.br.backend.viamedia.storage.service;

import com.br.backend.viamedia.commons.exception.DomainRuleViolationException;
import com.br.backend.viamedia.commons.validation.DomainGuard;
import com.br.backend.viamedia.storage.dto.FileDto;
import com.br.backend.viamedia.storage.dto.StoredFileDto;
import com.br.backend.viamedia.storage.enums.FileFormat;
import com.br.backend.viamedia.storage.enums.FileVisibility;
import com.br.backend.viamedia.storage.s3.ObjectStorageClient;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageInputStream;
import javax.imageio.stream.ImageOutputStream;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Iterator;
import java.util.UUID;

/**
 * Cópias de fotos sem metadados pessoais, para partilhar com a marca: a imagem é descodificada e codificada de
 * novo só com os píxeis, sem EXIF, XMP nem outros blocos (GPS, aparelho, data). Funciona com JPG e PNG; o HEIC não
 * tem codificador no Java, por isso as fotos que a marca vê são enviadas em JPG (RNF-07). O original fica intacto,
 * como prova. As dimensões são lidas antes de descodificar e uma imagem acima de 40 megapíxeis é recusada, para que
 * um ficheiro pequeno com dimensões enormes não esgote a memória.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 08/12/2026
 */
@Service
@RequiredArgsConstructor
public class ImageSanitizationService {

	private static final float JPEG_QUALITY = 0.92f;

	private static final long MAXIMUM_PIXELS = 40_000_000L;

	private static final int FIRST_IMAGE = 0;

	private final ObjectStorageClient storage;

	private final FileStorageService fileStorage;

	private final FileConfirmationService confirmation;

	public FileDto metadataFreeCopy(UUID fileId, UUID requestedBy) {
		StoredFileDto original = confirmation.ready(fileId);
		FileFormat format = FileFormat.byExtension(original.getObjectKey())
				.filter(FileFormat::isSanitizable)
				.orElseThrow(() -> new DomainRuleViolationException("Só é possível gerar cópias sem metadados de imagens JPG ou PNG."));
		byte[] pixelsOnly = reencode(storage.read(original.getBucket(), original.getObjectKey()), format);
		UUID copyId = fileStorage.store(pixelsOnly, format, original.getOriginalName(), FileVisibility.PRIVATE, requestedBy);
		return fileStorage.describe(copyId);
	}

	static byte[] reencode(byte[] content, FileFormat format) {
		try (ImageInputStream input = ImageIO.createImageInputStream(new ByteArrayInputStream(content))) {
			ByteArrayOutputStream output = new ByteArrayOutputStream();
			write(decodeWithinLimit(input), format, output);
			return output.toByteArray();
		}
		catch (IOException exception) {
			throw unreadable();
		}
	}

	private static BufferedImage decodeWithinLimit(ImageInputStream input) throws IOException {
		Iterator<ImageReader> readers = ImageIO.getImageReaders(input);
		if (!readers.hasNext()) {
			throw unreadable();
		}
		ImageReader reader = readers.next();
		try {
			reader.setInput(input, true, true);
			long pixels = (long) reader.getWidth(FIRST_IMAGE) * reader.getHeight(FIRST_IMAGE);
			DomainGuard.require(pixels <= MAXIMUM_PIXELS, "A imagem é demasiado grande: o máximo é de 40 megapíxeis.");
			return reader.read(FIRST_IMAGE);
		}
		finally {
			reader.dispose();
		}
	}

	private static void write(BufferedImage image, FileFormat format, ByteArrayOutputStream output) throws IOException {
		if (format == FileFormat.PNG) {
			ImageIO.write(image, format.getExtension(), output);
			return;
		}
		ImageWriter writer = ImageIO.getImageWritersByFormatName(format.getExtension()).next();
		ImageWriteParam quality = writer.getDefaultWriteParam();
		quality.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
		quality.setCompressionQuality(JPEG_QUALITY);
		try (ImageOutputStream stream = ImageIO.createImageOutputStream(output)) {
			writer.setOutput(stream);
			writer.write(null, new IIOImage(image, null, null), quality);
		}
		finally {
			writer.dispose();
		}
	}

	private static DomainRuleViolationException unreadable() {
		return new DomainRuleViolationException("Não foi possível ler a imagem.");
	}

}
