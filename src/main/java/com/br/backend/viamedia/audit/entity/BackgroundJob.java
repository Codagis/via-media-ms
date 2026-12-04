package com.br.backend.viamedia.audit.entity;

import com.br.backend.viamedia.audit.enums.JobStatus;
import com.br.backend.viamedia.commons.entity.AuditableEntity;
import com.br.backend.viamedia.commons.validation.DomainGuard;
import com.br.backend.viamedia.commons.vo.FileReference;
import jakarta.persistence.AttributeOverride;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Tarefa assíncrona pedida por uma pessoa (importação de veículos por CSV, geração do ZIP de recibos,
 * exportações): estado, quantos registos criou, erros encontrados e o ficheiro de resultado na nuvem.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Getter
@Entity
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "background_job", indexes = @Index(name = "ix_background_job_requested_by", columnList = "requested_by, created_at DESC"))
public class BackgroundJob extends AuditableEntity {

	private static final String[] NO_ERRORS = new String[0];

	@Column(name = "type", nullable = false, updatable = false, length = 60)
	private String type;

	@Enumerated(EnumType.STRING)
	@Column(name = "status", nullable = false, length = 10)
	private JobStatus status = JobStatus.RUNNING;

	@Column(name = "requested_by", nullable = false, updatable = false)
	private UUID requestedBy;

	@Column(name = "created_count")
	private Integer createdCount;

	@JdbcTypeCode(SqlTypes.ARRAY)
	@Column(name = "errors", columnDefinition = "text[]")
	private String[] errors;

	@Embedded
	@AttributeOverride(name = "fileId", column = @Column(name = "result_file_id"))
	@AttributeOverride(name = "url", column = @Column(name = "result_url", length = FileReference.MAXIMUM_URL_LENGTH))
	private FileReference result;

	@Column(name = "finished_at")
	private Instant finishedAt;

	public BackgroundJob(String type, UUID requestedBy) {
		this.type = DomainGuard.maxLength(type, 60, "O tipo de tarefa");
		this.requestedBy = DomainGuard.notNull(requestedBy, "Quem pede");
	}

	public void complete(int createdCount, List<String> errors, FileReference result) {
		finish(JobStatus.DONE, errors);
		this.createdCount = DomainGuard.notNegative(createdCount, "Os registos criados");
		this.result = result;
	}

	public void fail(List<String> errors) {
		finish(JobStatus.FAILED, errors);
	}

	public List<String> errors() {
		return List.of(Objects.requireNonNullElse(errors, NO_ERRORS));
	}

	private void finish(JobStatus outcome, List<String> errors) {
		this.status = status.transitionTo(outcome);
		this.errors = Objects.requireNonNullElse(errors, List.<String>of()).toArray(NO_ERRORS);
		this.finishedAt = Instant.now().truncatedTo(ChronoUnit.MICROS);
	}

}
