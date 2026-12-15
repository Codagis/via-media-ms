package com.br.backend.viamedia.campaign.dto;

import java.time.Instant;
import java.util.Map;

/**
 * Snapshot do contrato congelado na publicação: a versão, os termos, o hash SHA-256 do JSON canónico dos
 * termos (chaves por ordem alfabética, sem espaços) e o instante em que foi congelado.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 15/12/2026
 */
public record ContractSnapshotDto(int version, Map<String, Object> terms, String sha256, Instant frozenAt) {
}
