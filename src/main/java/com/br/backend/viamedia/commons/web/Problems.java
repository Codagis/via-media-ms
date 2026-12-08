package com.br.backend.viamedia.commons.web;

import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;

import java.net.URI;

/**
 * Fábrica das respostas de erro da API no formato RFC 9457 (Problem Details): cada erro tem um código
 * estável ({@code code}) que o cliente pode tratar, e o tipo correspondente em
 * {@code urn:via-media:problem:<código>}.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
public final class Problems {

	private static final String TYPE_PREFIX = "urn:via-media:problem:";

	private Problems() {
	}

	public static ProblemDetail of(HttpStatusCode status, String code, String title, String detail) {
		ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
		problem.setType(URI.create(TYPE_PREFIX + code));
		problem.setTitle(title);
		problem.setProperty("code", code);
		return problem;
	}

}
