package com.br.backend.viamedia.commons.vo;

import com.br.backend.viamedia.commons.validation.DomainGuard;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/**
 * Intervalo fechado de datas civis (início e fim incluídos), usado nos períodos das campanhas, das
 * reservas de veículos e das prestações de pagamento.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Embeddable
public record DateRange(
		@Column(name = "starts_on") LocalDate startsOn,
		@Column(name = "ends_on") LocalDate endsOn) {

	public DateRange {
		DomainGuard.notNull(startsOn, "A data de início");
		DomainGuard.notNull(endsOn, "A data de fim");
		DomainGuard.require(!endsOn.isBefore(startsOn), "A data de fim não pode ser anterior à de início.");
	}

	public static DateRange of(LocalDate startsOn, LocalDate endsOn) {
		return new DateRange(startsOn, endsOn);
	}

	public boolean contains(LocalDate date) {
		return !date.isBefore(startsOn) && !date.isAfter(endsOn);
	}

	public boolean overlaps(DateRange other) {
		return !other.endsOn.isBefore(startsOn) && !other.startsOn.isAfter(endsOn);
	}

	public long days() {
		return ChronoUnit.DAYS.between(startsOn, endsOn) + 1;
	}

}
