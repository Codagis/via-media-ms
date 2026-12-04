package com.br.backend.viamedia.security.web;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Escreve as respostas de erro dos filtros de segurança (401 e 403) no mesmo formato RFC 9457 usado
 * pelo resto da API, sem revelar detalhes internos da validação do token.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Component
@RequiredArgsConstructor
public class ProblemResponseWriter {

	private static final String TYPE_PREFIX = "urn:via-media:problem:";

	private final JsonMapper jsonMapper;

	public void write(HttpServletRequest request, HttpServletResponse response, HttpStatus status, String code, String title, String detail)
			throws IOException {
		Map<String, Object> body = new LinkedHashMap<>();
		body.put("type", TYPE_PREFIX + code);
		body.put("title", title);
		body.put("status", status.value());
		body.put("detail", detail);
		body.put("instance", request.getRequestURI());
		body.put("code", code);
		response.setStatus(status.value());
		response.setCharacterEncoding(StandardCharsets.UTF_8.name());
		response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
		response.setHeader(HttpHeaders.CACHE_CONTROL, "no-store");
		jsonMapper.writeValue(response.getOutputStream(), body);
	}

}
