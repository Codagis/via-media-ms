package com.br.backend.viamedia.audit.enums;

import com.br.backend.viamedia.commons.enums.DomainEnum;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Operação de escrita registada automaticamente pela base de dados no histórico de alterações de cada tabela.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Getter
@RequiredArgsConstructor
public enum ChangeOperation implements DomainEnum {

	INSERT("Criação", "Registo novo; guarda o registo completo."),

	UPDATE("Alteração", "Registo alterado; guarda apenas as colunas que mudaram, antes e depois."),

	DELETE("Remoção", "Registo apagado; guarda o registo completo como estava."),

	TRUNCATE("Limpeza da tabela", "Todos os registos da tabela apagados de uma só vez.");

	private final String label;

	private final String description;

}
