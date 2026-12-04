package com.br.backend.viamedia.audit.enums;

import com.br.backend.viamedia.commons.enums.LifecycleEnum;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Map;
import java.util.Set;

/**
 * Estado de uma tarefa assíncrona (importação de veículos por CSV, geração de ficheiros, exportações), do arranque até ao resultado.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Getter
@RequiredArgsConstructor
public enum JobStatus implements LifecycleEnum<JobStatus> {

	RUNNING("Em execução", "A tarefa foi pedida e está a ser processada."),

	DONE("Concluída", "A tarefa terminou e o resultado está disponível."),

	FAILED("Falhou", "A tarefa terminou com erro; os erros ficam registados na própria tarefa.");

	private static final Map<JobStatus, Set<JobStatus>> TRANSITIONS = Map.ofEntries(
			Map.entry(RUNNING, Set.of(DONE, FAILED)),
			Map.entry(DONE, Set.of()),
			Map.entry(FAILED, Set.of()));

	private final String label;

	private final String description;

	@Override
	public Set<JobStatus> nextStates() {
		return TRANSITIONS.get(this);
	}

}
