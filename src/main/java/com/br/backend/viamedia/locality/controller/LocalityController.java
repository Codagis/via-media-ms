package com.br.backend.viamedia.locality.controller;

import com.br.backend.viamedia.locality.dto.LocationDto;
import com.br.backend.viamedia.locality.dto.PhoneCodeDto;
import com.br.backend.viamedia.locality.service.LocalityQueryService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;
import java.util.List;

/**
 * Listas de referência dos formulários: distritos e concelhos, e indicativos de telefone. São públicas, porque o
 * cadastro de empresa (T-00.02) as usa antes de haver conta, e quase nunca mudam, por isso o browser guarda-as em
 * cache durante um dia.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 09/12/2026
 */
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class LocalityController {

	private static final CacheControl ONE_DAY = CacheControl.maxAge(Duration.ofDays(1)).cachePublic();

	private final LocalityQueryService localities;

	@GetMapping("/locations")
	public ResponseEntity<List<LocationDto>> locations() {
		return ResponseEntity.ok().cacheControl(ONE_DAY).body(localities.locations());
	}

	@GetMapping("/phone-codes")
	public ResponseEntity<List<PhoneCodeDto>> phoneCodes() {
		return ResponseEntity.ok().cacheControl(ONE_DAY).body(localities.phoneCodes());
	}

}
