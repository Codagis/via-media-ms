package com.br.backend.viamedia.retention.config;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

/**
 * Limpeza RGPD (PA-12): quando corre e quanto tempo se guarda cada coisa.
 * <ul>
 *   <li>{@code gpsPoints}: pontos de GPS detalhados, contados do fim da campanha (os km agregados ficam);</li>
 *   <li>{@code photos}: fotos da instalação e da remoção, contadas do fim da campanha;</li>
 *   <li>{@code identityDocuments}: Cartão de Cidadão e documento do gerente, contados do encerramento da conta (nas
 *   contas ativas ficam).</li>
 * </ul>
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 10/12/2026
 */
@Validated
@ConfigurationProperties("via-media.retention")
public record RetentionProperties(
		boolean enabled,
		@NotBlank String cron,
		@NotNull Duration gpsPoints,
		@NotNull Duration photos,
		@NotNull Duration identityDocuments,
		@Positive int batchSize) {
}
