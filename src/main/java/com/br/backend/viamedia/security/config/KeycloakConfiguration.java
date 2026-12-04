package com.br.backend.viamedia.security.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.ClientHttpRequestFactory;
import org.springframework.http.client.JdkClientHttpRequestFactory;

import java.net.http.HttpClient;

/**
 * Cliente HTTP usado para falar com o Keycloak: tempos limite curtos e sem seguir redirecionamentos,
 * para que uma falha do fornecedor de identidade não prenda os pedidos da API.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Configuration(proxyBeanMethods = false)
public class KeycloakConfiguration {

	@Bean
	ClientHttpRequestFactory keycloakRequestFactory(KeycloakProperties properties) {
		HttpClient httpClient = HttpClient.newBuilder()
				.connectTimeout(properties.connectTimeout())
				.followRedirects(HttpClient.Redirect.NEVER)
				.build();
		JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(httpClient);
		factory.setReadTimeout(properties.readTimeout());
		return factory;
	}

}
