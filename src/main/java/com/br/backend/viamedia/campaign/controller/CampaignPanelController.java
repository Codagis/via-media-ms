package com.br.backend.viamedia.campaign.controller;

import com.br.backend.viamedia.campaign.dto.CampaignCancelRequest;
import com.br.backend.viamedia.campaign.dto.CampaignDashboardDto;
import com.br.backend.viamedia.campaign.dto.CampaignDto;
import com.br.backend.viamedia.campaign.dto.CampaignVehicleRowDto;
import com.br.backend.viamedia.campaign.dto.PhotoDto;
import com.br.backend.viamedia.campaign.dto.VehiclePositionRowDto;
import com.br.backend.viamedia.campaign.enums.CampaignVehicleStatus;
import com.br.backend.viamedia.campaign.service.CampaignPanelService;
import com.br.backend.viamedia.security.authentication.AuthenticatedUser;
import com.br.backend.viamedia.storage.dto.StoredFileDto;
import com.br.backend.viamedia.storage.service.FileAccessService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Painel da campanha da empresa de publicidade (T-02.03): o resumo, os carros, as fotos por matrícula, o mapa, os
 * recibos num ZIP e as ações de cancelar a campanha e retirar um carro sem resposta. A conta vem sempre da sessão; a
 * campanha de outra conta responde 404.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 15/12/2026
 */
@Validated
@RestController
@RequestMapping("/api/v1/campaigns/{id}")
@RequiredArgsConstructor
public class CampaignPanelController {

	private static final MediaType ZIP = MediaType.parseMediaType("application/zip");

	private static final String RECEIPTS_ARCHIVE = "recibos-da-campanha.zip";

	private final CampaignPanelService panel;

	private final FileAccessService files;

	@GetMapping("/dashboard")
	@PreAuthorize("hasAnyRole('AGENCY_ADMIN', 'AGENCY_USER')")
	public CampaignDashboardDto dashboard(@PathVariable UUID id, @AuthenticationPrincipal AuthenticatedUser principal) {
		return panel.dashboard(principal, id);
	}

	@GetMapping("/vehicles")
	@PreAuthorize("hasAnyRole('AGENCY_ADMIN', 'AGENCY_USER')")
	public List<CampaignVehicleRowDto> vehicles(@PathVariable UUID id, @RequestParam(required = false) Set<CampaignVehicleStatus> status,
			@RequestParam(required = false) @Size(max = 8, message = "Pesquise a matrícula com no máximo 8 caracteres.") String plate,
			@AuthenticationPrincipal AuthenticatedUser principal) {
		return panel.vehicles(principal, id, Optional.ofNullable(status).orElse(Set.of()), plate);
	}

	@PostMapping("/vehicles/{campaignVehicleId}/release")
	@PreAuthorize("hasAnyRole('AGENCY_ADMIN', 'AGENCY_USER')")
	public CampaignVehicleRowDto release(@PathVariable UUID id, @PathVariable UUID campaignVehicleId, @AuthenticationPrincipal AuthenticatedUser principal) {
		return panel.releaseUnconfirmed(principal, id, campaignVehicleId);
	}

	@GetMapping("/photos")
	@PreAuthorize("hasAnyRole('AGENCY_ADMIN', 'AGENCY_USER')")
	public List<PhotoDto> photos(@PathVariable UUID id,
			@RequestParam @NotBlank(message = "Indique a matrícula.") @Size(max = 8, message = "A matrícula tem no máximo 8 caracteres.") String plate,
			@AuthenticationPrincipal AuthenticatedUser principal) {
		return panel.photos(principal, id, plate);
	}

	@GetMapping("/positions")
	@PreAuthorize("hasAnyRole('AGENCY_ADMIN', 'AGENCY_USER')")
	public List<VehiclePositionRowDto> positions(@PathVariable UUID id, @AuthenticationPrincipal AuthenticatedUser principal) {
		return panel.positions(principal, id);
	}

	@GetMapping("/receipts/archive")
	@PreAuthorize("hasAnyRole('AGENCY_ADMIN', 'AGENCY_USER')")
	public ResponseEntity<StreamingResponseBody> receipts(@PathVariable UUID id, @AuthenticationPrincipal AuthenticatedUser principal) {
		List<StoredFileDto> archived = panel.receiptsArchive(principal, id);
		ContentDisposition disposition = ContentDisposition.attachment().filename(RECEIPTS_ARCHIVE, StandardCharsets.UTF_8).build();
		return ResponseEntity.ok()
				.contentType(ZIP)
				.header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
				.body(output -> files.writeArchive(archived, output));
	}

	@PostMapping("/cancel")
	@PreAuthorize("hasAnyRole('AGENCY_ADMIN', 'AGENCY_USER')")
	public CampaignDto cancel(@PathVariable UUID id, @Valid @RequestBody CampaignCancelRequest request, @AuthenticationPrincipal AuthenticatedUser principal) {
		return panel.cancel(principal, id, request.reason());
	}

}
