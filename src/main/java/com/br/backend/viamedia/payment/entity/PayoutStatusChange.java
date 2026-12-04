package com.br.backend.viamedia.payment.entity;

import com.br.backend.viamedia.commons.entity.CreatedEntity;
import com.br.backend.viamedia.commons.validation.DomainGuard;
import com.br.backend.viamedia.payment.enums.PayoutStatus;
import com.br.backend.viamedia.payment.vo.StatusActor;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Immutable;

import java.util.UUID;

/**
 * Entrada imutável da linha do tempo de um recibo: o novo estado, quem o mudou e a nota associada.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Getter
@Entity
@Immutable
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "payout_status_change", indexes = @Index(name = "ix_payout_status_change_payout", columnList = "payout_id, created_at"))
public class PayoutStatusChange extends CreatedEntity {

	@Getter(AccessLevel.NONE)
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "payout_id", nullable = false, updatable = false)
	private PayoutRequest payout;

	@Enumerated(EnumType.STRING)
	@Column(name = "status", nullable = false, length = 20)
	private PayoutStatus status;

	@Column(name = "changed_by")
	private UUID changedBy;

	@Column(name = "changed_by_name", nullable = false, length = 150)
	private String changedByName;

	@Column(name = "note", length = 1000)
	private String note;

	PayoutStatusChange(PayoutRequest payout, PayoutStatus status, StatusActor actor, String note) {
		this.payout = DomainGuard.notNull(payout, "O recibo");
		this.status = DomainGuard.notNull(status, "O estado");
		this.changedBy = DomainGuard.notNull(actor, "O autor").id();
		this.changedByName = actor.name();
		this.note = DomainGuard.optionalMaxLength(note, 1000, "A nota");
	}

}
