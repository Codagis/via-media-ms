package com.br.backend.viamedia.payment.enums;

import com.br.backend.viamedia.commons.enums.LifecycleEnum;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Map;
import java.util.Set;

/**
 * Ciclo do pedido de pagamento a um participante. Um recibo recusado volta a ser pedido.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Getter
@RequiredArgsConstructor
public enum PayoutStatus implements LifecycleEnum<PayoutStatus> {

	REQUESTED("Pedido", "Pagamento pedido."),

	AWAITING_INVOICE("A aguardar recibo", "Aguarda o documento fiscal do participante."),

	INVOICE_UPLOADED("Recibo enviado", "Documento fiscal enviado e por conferir."),

	INVOICE_VALID("Recibo válido", "Documento fiscal conferido."),

	APPROVED("Aprovado", "Pagamento aprovado e pronto para lote."),

	PAID("Pago", "Transferência feita."),

	REJECTED("Recusado", "Pedido recusado."),

	FAILED("Falhou", "A transferência falhou e será repetida.");

	private static final Map<PayoutStatus, Set<PayoutStatus>> TRANSITIONS = Map.ofEntries(
			Map.entry(REQUESTED, Set.of(AWAITING_INVOICE, REJECTED)),
			Map.entry(AWAITING_INVOICE, Set.of(INVOICE_UPLOADED, REJECTED)),
			Map.entry(INVOICE_UPLOADED, Set.of(INVOICE_VALID, AWAITING_INVOICE)),
			Map.entry(INVOICE_VALID, Set.of(APPROVED)),
			Map.entry(APPROVED, Set.of(PAID, FAILED)),
			Map.entry(FAILED, Set.of(APPROVED)),
			Map.entry(PAID, Set.of()),
			Map.entry(REJECTED, Set.of()));

	private final String label;

	private final String description;

	@Override
	public Set<PayoutStatus> nextStates() {
		return TRANSITIONS.get(this);
	}

}
