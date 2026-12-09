package com.br.backend.viamedia.security;

import com.br.backend.viamedia.security.config.BotProtectionProperties;
import com.br.backend.viamedia.security.turnstile.TurnstileClient;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Testes da verificação anti-bot (Cloudflare Turnstile) contra um servidor local que faz de Cloudflare: desligada
 * aceita tudo; ligada só aceita um token que a Cloudflare confirma, e recusa o token em falta, o token recusado e
 * a falta de resposta. Confirma também que a chave secreta, o token e o IP seguem no pedido.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 08/12/2026
 */
class TurnstileClientTests {

	private final AtomicReference<String> received = new AtomicReference<>();

	private HttpServer server;

	@BeforeEach
	void startCloudflare() throws IOException {
		server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
		server.createContext("/siteverify", exchange -> {
			String form = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
			received.set(form);
			byte[] body = ("{\"success\":" + form.contains("response=bom") + ",\"error-codes\":[]}").getBytes(StandardCharsets.UTF_8);
			exchange.getResponseHeaders().add("Content-Type", "application/json");
			exchange.sendResponseHeaders(200, body.length);
			try (OutputStream output = exchange.getResponseBody()) {
				output.write(body);
			}
		});
		server.start();
	}

	@AfterEach
	void stopCloudflare() {
		server.stop(0);
	}

	@Test
	void disabledCheckAcceptsEveryRequest() {
		TurnstileClient client = new TurnstileClient(new BotProtectionProperties(false, null, verifyUri()));
		assertThat(client.isHuman(null, "10.0.0.1")).isTrue();
		assertThat(received.get()).isNull();
	}

	@Test
	void enabledCheckOnlyAcceptsTokensConfirmedByCloudflare() {
		TurnstileClient client = new TurnstileClient(new BotProtectionProperties(true, "segredo-teste", verifyUri()));
		assertThat(client.isHuman("bom", "10.0.0.1")).isTrue();
		assertThat(received.get()).contains("secret=segredo-teste").contains("response=bom").contains("remoteip=10.0.0.1");
		assertThat(client.isHuman("mau", "10.0.0.1")).isFalse();
		assertThat(client.isHuman(" ", "10.0.0.1")).isFalse();
		assertThat(client.isHuman(null, "10.0.0.1")).isFalse();
	}

	@Test
	void unreachableCloudflareRefusesTheRequest() {
		TurnstileClient client = new TurnstileClient(new BotProtectionProperties(true, "segredo-teste", verifyUri()));
		server.stop(0);
		assertThat(client.isHuman("bom", "10.0.0.1")).isFalse();
	}

	@Test
	void enabledCheckWithoutSecretIsInvalidConfiguration() {
		assertThat(new BotProtectionProperties(true, " ", verifyUri()).isSecretPresentWhenEnabled()).isFalse();
		assertThat(new BotProtectionProperties(false, null, verifyUri()).isSecretPresentWhenEnabled()).isTrue();
	}

	private URI verifyUri() {
		return URI.create("http://127.0.0.1:" + server.getAddress().getPort() + "/siteverify");
	}

}
