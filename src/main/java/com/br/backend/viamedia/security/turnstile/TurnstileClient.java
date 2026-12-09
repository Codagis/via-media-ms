package com.br.backend.viamedia.security.turnstile;

import com.br.backend.viamedia.security.config.BotProtectionProperties;
import com.br.backend.viamedia.security.dto.TurnstileVerification;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.Optional;

/**
 * Confirma na Cloudflare que o token Turnstile enviado pelo formulário é de uma pessoa e não de um script.
 * Desligada, aceita tudo. Ligada, um token em falta ou recusado, ou a Cloudflare sem responder, conta como não
 * confirmado: na dúvida o cadastro não avança.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 08/12/2026
 */
@Component
public class TurnstileClient {

	private static final Logger LOGGER = LoggerFactory.getLogger(TurnstileClient.class);

	private static final Duration TIMEOUT = Duration.ofSeconds(5);

	private final BotProtectionProperties properties;

	private final RestClient client;

	public TurnstileClient(BotProtectionProperties properties) {
		this.properties = properties;
		JdkClientHttpRequestFactory requests = new JdkClientHttpRequestFactory(HttpClient.newBuilder().connectTimeout(TIMEOUT).build());
		requests.setReadTimeout(TIMEOUT);
		this.client = RestClient.builder().requestFactory(requests).build();
	}

	public boolean isHuman(String token, String remoteAddress) {
		if (!properties.enabled()) {
			return true;
		}
		return Optional.ofNullable(token).filter(value -> !value.isBlank()).map(value -> verify(value, remoteAddress)).orElse(false);
	}

	private boolean verify(String token, String remoteAddress) {
		MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
		form.add("secret", properties.secretKey());
		form.add("response", token);
		form.add("remoteip", remoteAddress);
		try {
			return Optional.ofNullable(client.post().uri(properties.verifyUri()).contentType(MediaType.APPLICATION_FORM_URLENCODED).body(form)
					.retrieve().body(TurnstileVerification.class))
					.map(TurnstileVerification::success)
					.orElse(false);
		}
		catch (RestClientException exception) {
			LOGGER.warn("A verificação anti-bot não respondeu; o cadastro foi recusado.", exception);
			return false;
		}
	}

}
