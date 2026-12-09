package com.br.backend.viamedia.plan.controller;

import com.br.backend.viamedia.plan.dto.PlanDto;
import com.br.backend.viamedia.plan.service.PlanQueryService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Planos de serviço que uma empresa de publicidade ou marca direta pode escolher. É público: o cadastro de
 * empresa (T-00.02) mostra-os antes de haver conta.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 08/12/2026
 */
@RestController
@RequestMapping("/api/v1/plans")
@RequiredArgsConstructor
public class PlanController {

	private final PlanQueryService plans;

	@GetMapping
	public List<PlanDto> selectable() {
		return plans.selectablePlans();
	}

}
