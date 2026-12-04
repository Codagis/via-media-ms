package com.br.backend.viamedia.commons.vo;

import com.br.backend.viamedia.commons.validation.DomainGuard;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Marcação num local, dia e hora, como a instalação ou a remoção do vinil numa oficina.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Embeddable
public record ScheduledPlace(
		@Column(name = "scheduled_date") LocalDate date,
		@Column(name = "scheduled_time") LocalTime time,
		@Column(name = "location", length = 300) String location) {

	public static final int MAXIMUM_LOCATION_LENGTH = 300;

	public ScheduledPlace {
		DomainGuard.notNull(date, "A data");
		DomainGuard.notNull(time, "A hora");
		location = DomainGuard.maxLength(location, MAXIMUM_LOCATION_LENGTH, "O local");
	}

	public static ScheduledPlace of(LocalDate date, LocalTime time, String location) {
		return new ScheduledPlace(date, time, location);
	}

}
