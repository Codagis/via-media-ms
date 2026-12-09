package com.br.backend.viamedia.storage.s3;

import java.io.Serial;

/**
 * O armazenamento de ficheiros não está configurado ou não respondeu: a operação não foi feita e pode ser repetida
 * mais tarde.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 08/12/2026
 */
public class StorageUnavailableException extends RuntimeException {

	@Serial
	private static final long serialVersionUID = 1L;

	public StorageUnavailableException(String message) {
		super(message);
	}

	public StorageUnavailableException(String message, Throwable cause) {
		super(message, cause);
	}

}
