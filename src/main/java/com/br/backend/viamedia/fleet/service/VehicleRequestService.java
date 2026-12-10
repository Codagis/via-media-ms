package com.br.backend.viamedia.fleet.service;

import com.br.backend.viamedia.commons.enums.VehicleCategory;
import com.br.backend.viamedia.commons.exception.InvalidFieldsException;
import com.br.backend.viamedia.commons.exception.ResourceConflictException;
import com.br.backend.viamedia.commons.exception.ResourceNotFoundException;
import com.br.backend.viamedia.fleet.dto.VehicleModelRequest;
import com.br.backend.viamedia.fleet.dto.VehicleModelRequestDecidedEvent;
import com.br.backend.viamedia.fleet.dto.VehicleModelRequestedEvent;
import com.br.backend.viamedia.fleet.dto.VehicleRequestDecision;
import com.br.backend.viamedia.fleet.dto.VehicleRequestDto;
import com.br.backend.viamedia.fleet.dto.VehicleRequestRowDto;
import com.br.backend.viamedia.fleet.entity.CatalogModel;
import com.br.backend.viamedia.fleet.entity.VehicleRequest;
import com.br.backend.viamedia.fleet.enums.CatalogSource;
import com.br.backend.viamedia.fleet.enums.UberCategory;
import com.br.backend.viamedia.fleet.enums.VehicleRequestStatus;
import com.br.backend.viamedia.fleet.repository.CatalogModelRepository;
import com.br.backend.viamedia.fleet.repository.VehicleRequestRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Pedidos de inclusão de um modelo que não está no catálogo («Não encontra a marca ou o modelo? Peça a inclusão à Via
 * Media»): a frota ou o motorista independente pedem (no cadastro do independente, o pedido nasce com a conta), cada
 * conta vê os seus pedidos e a Via Media decide. Ao incluir, o modelo entra no catálogo com as categorias da Uber
 * escolhidas e os veículos desse modelo ainda sem categorias passam a tê-las. Uma recusa leva sempre o motivo.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 10/12/2026
 */
@Service
@RequiredArgsConstructor
public class VehicleRequestService {

	private static final String MODEL_FIELD = "model";

	private static final String CATEGORIES_FIELD = "categories";

	private static final String NOTE_FIELD = "note";

	private static final String SEPARATOR = ",";

	private final VehicleRequestRepository requests;

	private final CatalogModelRepository catalog;

	private final VehicleRegistrationService vehicles;

	private final ApplicationEventPublisher events;

	@Transactional
	public VehicleRequestDto request(UUID organizationId, UUID requestedBy, VehicleModelRequest request) {
		if (catalog.findIdByName(request.brand(), request.model()).isPresent()) {
			throw new InvalidFieldsException(Map.of(MODEL_FIELD, "Este modelo já está na lista: escolha-o na lista de modelos."));
		}
		if (requests.existsPending(organizationId, request.brand(), request.model())) {
			throw new ResourceConflictException("Já pediu a inclusão deste carro. A Via Media avisa quando o pedido for decidido.");
		}
		UUID requestId = requestOnSignup(organizationId, requestedBy, request);
		events.publishEvent(new VehicleModelRequestedEvent(requestId, organizationId, request.brand().strip(), request.model().strip()));
		return view(requestId);
	}

	@Transactional(propagation = Propagation.MANDATORY)
	public UUID requestOnSignup(UUID organizationId, UUID requestedBy, VehicleModelRequest request) {
		return requests.saveAndFlush(new VehicleRequest(organizationId, requestedBy, request.brand().strip(), request.model().strip(), null,
				Optional.ofNullable(request.note()).map(String::strip).filter(note -> !note.isEmpty()).orElse(null))).getId();
	}

	@Transactional(readOnly = true)
	public List<VehicleRequestDto> ofOrganization(UUID organizationId) {
		return requests.findRows(Optional.of(organizationId), Optional.empty()).stream().map(VehicleRequestService::toDto).toList();
	}

	@Transactional(readOnly = true)
	public List<VehicleRequestDto> all(Optional<VehicleRequestStatus> status) {
		return requests.findRows(Optional.empty(), status).stream().map(VehicleRequestService::toDto).toList();
	}

	@Transactional
	public VehicleRequestDto decide(UUID requestId, VehicleRequestDecision decision, UUID reviewer) {
		VehicleRequest request = requests.findById(requestId).orElseThrow(() -> new ResourceNotFoundException("Pedido de inclusão não encontrado."));
		Set<UberCategory> categories = Optional.ofNullable(decision.categories()).map(Set::copyOf).orElse(Set.of());
		Optional<String> note = Optional.ofNullable(decision.note()).map(String::strip).filter(text -> !text.isEmpty());
		boolean add = decision.add();
		if (add && categories.isEmpty()) {
			throw new InvalidFieldsException(Map.of(CATEGORIES_FIELD, "Escolha pelo menos uma categoria que o modelo faz."));
		}
		if (!add && note.isEmpty()) {
			throw new InvalidFieldsException(Map.of(NOTE_FIELD, "Indique o motivo da recusa."));
		}
		if (add) {
			include(request, categories, reviewer, note.orElse(null));
		}
		if (!add) {
			request.reject(reviewer, note.orElseThrow());
		}
		requests.saveAndFlush(request);
		events.publishEvent(new VehicleModelRequestDecidedEvent(request.getId(), request.getOrganizationId(), request.getRequestedBy(), request.getBrand(),
				request.getModel(), request.getStatus()));
		return view(requestId);
	}

	private void include(VehicleRequest request, Set<UberCategory> categories, UUID reviewer, String note) {
		CatalogModel model = catalog.findIdByName(request.getBrand(), request.getModel()).flatMap(catalog::findById)
				.orElseGet(() -> new CatalogModel(request.getBrand(), request.getModel(), CatalogSource.MANUAL, categories));
		model.reclassify(CatalogSource.MANUAL, categories);
		catalog.saveAndFlush(model);
		Set<VehicleCategory> campaign = EnumSet.noneOf(VehicleCategory.class);
		categories.stream().map(UberCategory::getCampaignCategory).forEach(campaign::add);
		vehicles.classifyAddedModel(request.getBrand(), request.getModel(), campaign);
		request.suggestCategories(categories);
		request.markAdded(reviewer, note);
	}

	private VehicleRequestDto view(UUID requestId) {
		return requests.findRow(requestId).map(VehicleRequestService::toDto).orElseThrow();
	}

	private static VehicleRequestDto toDto(VehicleRequestRowDto row) {
		Set<UberCategory> categories = Arrays.stream(row.getCategories().split(SEPARATOR)).filter(code -> !code.isBlank()).map(UberCategory::valueOf)
				.collect(Collectors.toCollection(() -> EnumSet.noneOf(UberCategory.class)));
		return new VehicleRequestDto(row.getId(), row.getOrganizationId(), row.getOrganizationName(), row.getRequestedByName(), row.getBrand(), row.getModel(),
				row.getNote(), row.getStatus(), categories, row.getResolution(), row.getCreatedAt(), row.getResolvedAt());
	}

}
