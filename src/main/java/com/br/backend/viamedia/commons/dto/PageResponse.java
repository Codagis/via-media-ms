package com.br.backend.viamedia.commons.dto;

import org.springframework.data.domain.Page;

import java.util.List;

/**
 * Página de resultados devolvida pela API, com um formato estável e independente do Spring Data.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
public record PageResponse<T>(List<T> content, int page, int size, long totalElements, int totalPages) {

	public static <T> PageResponse<T> of(Page<T> page) {
		return new PageResponse<>(List.copyOf(page.getContent()), page.getNumber(), page.getSize(), page.getTotalElements(), page.getTotalPages());
	}

}
