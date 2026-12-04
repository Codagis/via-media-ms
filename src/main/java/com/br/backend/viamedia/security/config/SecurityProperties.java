package com.br.backend.viamedia.security.config;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;
import java.util.List;

/**
 * Configuração da validação dos tokens emitidos pelo Keycloak e das regras de acesso da API. O emissor
 * é o endereço público do realm; as chaves públicas podem ser lidas por um endereço interno (rede do
 * Docker, por exemplo).
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Validated
@ConfigurationProperties("via-media.security")
public record SecurityProperties(
		@NotBlank String issuerUri,
		@NotBlank String jwkSetUri,
		@NotBlank String audience,
		@NotEmpty List<String> authorizedClients,
		@NotNull Duration clockSkew,
		@NotNull Duration stepUpMaxAge,
		@NotEmpty List<String> allowedOrigins) {

}
