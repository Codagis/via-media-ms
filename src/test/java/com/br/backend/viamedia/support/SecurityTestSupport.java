package com.br.backend.viamedia.support;

import com.br.backend.viamedia.commons.vo.EmailAddress;
import com.br.backend.viamedia.commons.vo.TaxNumber;
import com.br.backend.viamedia.identity.entity.User;
import com.br.backend.viamedia.identity.enums.UserRole;
import com.br.backend.viamedia.identity.repository.UserRepository;
import com.br.backend.viamedia.organization.entity.Organization;
import com.br.backend.viamedia.organization.repository.OrganizationRepository;
import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JOSEObjectType;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.JWSSigner;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import com.sun.net.httpserver.HttpServer;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.support.TransactionTemplate;

import java.io.IOException;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.UnaryOperator;

/**
 * Base dos testes de segurança: publica as chaves de um emissor de teste num servidor HTTP local, para
 * que a API valide os tokens com o mesmo descodificador e as mesmas regras de produção, e oferece
 * utilitários para emitir tokens e criar pessoas com o estado desejado.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
public abstract class SecurityTestSupport extends PostgresTestSupport {

	protected static final String ISSUER = "https://auth.test/realms/via-media";

	protected static final RSAKey SIGNING_KEY = generateKey("via-media-test");

	protected static final RSAKey FOREIGN_KEY = generateKey("via-media-test");

	private static final String PLATFORM_TAX_NUMBER = "509999999";

	private static final String JWK_SET_URI = publishKeys();

	@Autowired
	protected UserRepository users;

	@Autowired
	protected OrganizationRepository organizations;

	@Autowired
	protected TransactionTemplate transactions;

	@DynamicPropertySource
	static void issuer(DynamicPropertyRegistry registry) {
		registry.add("via-media.security.issuer-uri", () -> ISSUER);
		registry.add("via-media.security.jwk-set-uri", () -> JWK_SET_URI);
	}

	protected String person(Set<UserRole> roles, Consumer<User> state) {
		String subject = UUID.randomUUID().toString();
		UUID organizationId = organizations.findPlatformId().orElseGet(this::registerPlatform);
		transactions.executeWithoutResult(status -> {
			User user = new User(organizationId, "Pessoa de teste", EmailAddress.of(subject + "@viamedia.test"), roles);
			user.linkIdentity(subject);
			state.accept(user);
			users.save(user);
		});
		return subject;
	}

	protected static String bearer(String subject, UnaryOperator<JWTClaimsSet.Builder> claims) {
		return "Bearer " + sign(SIGNING_KEY, claims.apply(standardClaims(subject)).build());
	}

	protected static String bearer(String subject) {
		return bearer(subject, UnaryOperator.identity());
	}

	protected static UnaryOperator<JWTClaimsSet.Builder> withSecondFactor() {
		return claims -> claims.claim("amr", List.of("pwd", "otp"));
	}

	protected static JWTClaimsSet.Builder standardClaims(String subject) {
		Instant now = Instant.now();
		return new JWTClaimsSet.Builder()
				.issuer(ISSUER)
				.subject(subject)
				.audience(List.of("via-media-api", "account"))
				.issueTime(Date.from(now))
				.expirationTime(Date.from(now.plus(Duration.ofMinutes(5))))
				.claim("auth_time", now.getEpochSecond())
				.claim("typ", "Bearer")
				.claim("azp", "via-media-web")
				.claim("amr", List.of("pwd"));
	}

	protected static String sign(RSAKey key, JWTClaimsSet claims) {
		return sign(new JWSHeader.Builder(JWSAlgorithm.RS256).keyID(key.getKeyID()).type(JOSEObjectType.JWT).build(), signer(key), claims);
	}

	protected static String sign(JWSHeader header, JWSSigner signer, JWTClaimsSet claims) {
		try {
			SignedJWT jwt = new SignedJWT(header, claims);
			jwt.sign(signer);
			return jwt.serialize();
		}
		catch (JOSEException exception) {
			throw new IllegalStateException(exception);
		}
	}

	private UUID registerPlatform() {
		return transactions.execute(status -> organizations.save(Organization.registerPlatform("Via Media",
				TaxNumber.of(PLATFORM_TAX_NUMBER), EmailAddress.of("plataforma@viamedia.test"))).getId());
	}

	private static JWSSigner signer(RSAKey key) {
		try {
			return new RSASSASigner(key);
		}
		catch (JOSEException exception) {
			throw new IllegalStateException(exception);
		}
	}

	private static RSAKey generateKey(String keyId) {
		try {
			return new RSAKeyGenerator(2048).keyID(keyId).generate();
		}
		catch (JOSEException exception) {
			throw new IllegalStateException(exception);
		}
	}

	private static String publishKeys() {
		byte[] body = new JWKSet(SIGNING_KEY.toPublicJWK()).toString().getBytes(StandardCharsets.UTF_8);
		try {
			HttpServer server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
			server.createContext("/certs", exchange -> {
				exchange.getResponseHeaders().add("Content-Type", "application/json");
				exchange.sendResponseHeaders(200, body.length);
				try (OutputStream output = exchange.getResponseBody()) {
					output.write(body);
				}
			});
			server.start();
			return "http://127.0.0.1:" + server.getAddress().getPort() + "/certs";
		}
		catch (IOException exception) {
			throw new UncheckedIOException(exception);
		}
	}

}
