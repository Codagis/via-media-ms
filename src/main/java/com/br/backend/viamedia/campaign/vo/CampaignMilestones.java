package com.br.backend.viamedia.campaign.vo;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

/**
 * Marcos temporais do ciclo de vida de uma campanha: publicação, preenchimento das vagas, início,
 * conclusão e cancelamento. Cada marco produz uma nova instância imutável.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Embeddable
public record CampaignMilestones(
		@Column(name = "published_at") Instant publishedAt,
		@Column(name = "filled_at") Instant filledAt,
		@Column(name = "started_at") Instant startedAt,
		@Column(name = "completed_at") Instant completedAt,
		@Column(name = "cancelled_at") Instant cancelledAt) {

	public static final CampaignMilestones NONE = new CampaignMilestones(null, null, null, null, null);

	public CampaignMilestones published() {
		return new CampaignMilestones(now(), filledAt, startedAt, completedAt, cancelledAt);
	}

	public CampaignMilestones filled() {
		return new CampaignMilestones(publishedAt, now(), startedAt, completedAt, cancelledAt);
	}

	public CampaignMilestones started() {
		return new CampaignMilestones(publishedAt, filledAt, now(), completedAt, cancelledAt);
	}

	public CampaignMilestones completed() {
		return new CampaignMilestones(publishedAt, filledAt, startedAt, now(), cancelledAt);
	}

	public CampaignMilestones cancelled() {
		return new CampaignMilestones(publishedAt, filledAt, startedAt, completedAt, now());
	}

	private static Instant now() {
		return Instant.now().truncatedTo(ChronoUnit.MICROS);
	}

}
