package com.br.backend.viamedia.payment.entity;

import com.br.backend.viamedia.commons.entity.CreatedEntity;
import com.br.backend.viamedia.commons.validation.DomainGuard;
import com.br.backend.viamedia.commons.vo.FileReference;
import com.br.backend.viamedia.payment.enums.IssueEvent;
import com.br.backend.viamedia.payment.enums.IssueSide;
import com.br.backend.viamedia.payment.vo.StatusActor;
import jakarta.persistence.AttributeOverride;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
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
 * Mensagem imutável da conversa de um problema de pagamento, com o lado de quem escreve, o anexo
 * opcional guardado na nuvem e o evento associado (escalado, resolvido, recusado ou reenviado).
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Getter
@Entity
@Immutable
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "payment_issue_message", indexes = @Index(name = "ix_payment_issue_message_issue", columnList = "issue_id, created_at"))
public class PaymentIssueMessage extends CreatedEntity {

	@Getter(AccessLevel.NONE)
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "issue_id", nullable = false, updatable = false)
	private PaymentIssue issue;

	@Column(name = "author_id")
	private UUID authorId;

	@Column(name = "author_name", nullable = false, length = 150)
	private String authorName;

	@Enumerated(EnumType.STRING)
	@Column(name = "side", nullable = false, length = 10)
	private IssueSide side;

	@Column(name = "text", nullable = false, length = 2000)
	private String text;

	@Embedded
	@AttributeOverride(name = "fileId", column = @Column(name = "attachment_file_id"))
	@AttributeOverride(name = "url", column = @Column(name = "attachment_url", length = FileReference.MAXIMUM_URL_LENGTH))
	private FileReference attachment;

	@Enumerated(EnumType.STRING)
	@Column(name = "event", length = 10)
	private IssueEvent event;

	PaymentIssueMessage(PaymentIssue issue, StatusActor author, IssueSide side, String text, FileReference attachment, IssueEvent event) {
		this.issue = DomainGuard.notNull(issue, "O problema");
		this.authorId = DomainGuard.notNull(author, "O autor").id();
		this.authorName = author.name();
		this.side = DomainGuard.notNull(side, "O lado");
		this.text = DomainGuard.maxLength(text, 2000, "A mensagem");
		this.attachment = attachment;
		this.event = event;
	}

}
