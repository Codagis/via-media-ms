package com.br.backend.viamedia.storage.controller;

import com.br.backend.viamedia.commons.web.Problems;
import com.br.backend.viamedia.storage.s3.StorageUnavailableException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Converte as falhas do armazenamento de ficheiros (sem configuração ou sem resposta) em {@code 503} com o
 * código {@code storage_unavailable}, sem expor detalhes do fornecedor.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 08/12/2026
 */
@RestControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE)
public class StorageExceptionHandler {

	private static final Logger LOGGER = LoggerFactory.getLogger(StorageExceptionHandler.class);

	@ExceptionHandler(StorageUnavailableException.class)
	ProblemDetail storageUnavailable(StorageUnavailableException exception) {
		LOGGER.error("Falha no armazenamento de ficheiros", exception);
		return Problems.of(HttpStatus.SERVICE_UNAVAILABLE, "storage_unavailable", "Armazenamento indisponível",
				"Não foi possível guardar ou ler o ficheiro agora. Tente novamente dentro de momentos.");
	}

}
