package com.br.backend.viamedia.commons.vo;

import com.br.backend.viamedia.commons.validation.DomainGuard;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

/**
 * Quem fez uma ação e quando: aprovação, decisão, revisão ou resolução. Mantém juntos o autor e o
 * instante, que nunca fazem sentido separados.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Embeddable
public record ActorStamp(
		@Column(name = "actor_id") UUID actorId,
		@Column(name = "occurred_at") Instant occurredAt) {

	public ActorStamp {
		DomainGuard.notNull(actorId, "O autor da ação");
		DomainGuard.notNull(occurredAt, "O instante da ação");
	}

	public static ActorStamp now(UUID actorId) {
		return new ActorStamp(actorId, Instant.now().truncatedTo(ChronoUnit.MICROS));
	}

}
