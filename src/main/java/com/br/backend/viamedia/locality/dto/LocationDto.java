package com.br.backend.viamedia.locality.dto;

import java.util.List;

/**
 * Um distrito ou região autónoma com os seus concelhos, para as listas de distrito e concelho dos formulários.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 09/12/2026
 */
public record LocationDto(String district, List<String> municipalities) {
}
