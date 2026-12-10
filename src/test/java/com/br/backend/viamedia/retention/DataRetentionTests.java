package com.br.backend.viamedia.retention;

import com.br.backend.viamedia.commons.vo.EmailAddress;
import com.br.backend.viamedia.commons.vo.TaxNumber;
import com.br.backend.viamedia.identity.entity.User;
import com.br.backend.viamedia.identity.enums.UserRole;
import com.br.backend.viamedia.organization.entity.Organization;
import com.br.backend.viamedia.organization.enums.OrganizationType;
import com.br.backend.viamedia.retention.service.DataRetentionService;
import com.br.backend.viamedia.storage.service.FileStorageService;
import com.br.backend.viamedia.support.CampaignTestData;
import com.br.backend.viamedia.support.SecurityTestSupport;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

/**
 * Testes da limpeza RGPD (PA-12): os pontos de GPS 90 dias após o fim da campanha, as fotos da instalação e da
 * remoção 1 ano após o fim da campanha e os documentos de identificação 1 ano após o encerramento da conta, com os
 * ficheiros no armazenamento. O que ainda está no prazo, os km agregados, as fotos de danos, os documentos das contas
 * ativas e o certificado de matrícula ficam. O armazenamento é simulado.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 10/12/2026
 */
@SpringBootTest
class DataRetentionTests extends SecurityTestSupport {

	@Autowired
	DataRetentionService retention;

	@Autowired
	JdbcTemplate jdbc;

	@MockitoBean
	FileStorageService storage;

	@Test
	void deletesOnlyWhatIsPastItsTime() {
		UUID agency = organization(OrganizationType.AGENCY);
		UUID fleet = organization(OrganizationType.FLEET);
		UUID driver = member(fleet, false);

		UUID oldCampaign = CampaignTestData.campaign(jdbc, agency, "COMPLETED", LocalDate.now().minusDays(400));
		UUID oldParticipation = CampaignTestData.participation(jdbc, oldCampaign, fleet, driver, "COMPLETED");
		UUID recentCampaign = CampaignTestData.campaign(jdbc, agency, "COMPLETED", LocalDate.now().minusDays(10));
		UUID recentParticipation = CampaignTestData.participation(jdbc, recentCampaign, fleet, driver, "COMPLETED");
		gpsPoint(oldParticipation, driver);
		gpsPoint(oldParticipation, driver);
		gpsPoint(recentParticipation, driver);
		jdbc.update("INSERT INTO campaign_vehicle_km_daily (id, campaign_vehicle_id, day, km) VALUES (?, ?, current_date - 400, 12.5)", UUID.randomUUID(), oldParticipation);

		UUID device = device(driver);
		UUID oldInstallPhoto = photo(oldParticipation, "POST_INSTALL", device, driver);
		UUID oldDamagePhoto = photo(oldParticipation, "DAMAGE", device, driver);
		jdbc.update("INSERT INTO damage_record (id, campaign_vehicle_id, note, photo_id, recorded_by) VALUES (?, ?, 'Risco na porta', ?, ?)",
				UUID.randomUUID(), oldParticipation, oldDamagePhoto, driver);
		UUID recentPhoto = photo(recentParticipation, "PRE_REMOVAL", device, driver);
		UUID oldPhotoFile = jdbc.queryForObject("SELECT file_id FROM photo WHERE id = ?", UUID.class, oldInstallPhoto);

		UUID closedLongAgo = member(fleet, true);
		jdbc.update("UPDATE \"user\" SET closed_at = ? WHERE id = ?", Timestamp.from(Instant.now().minus(Duration.ofDays(400))), closedLongAgo);
		UUID closedRecently = member(fleet, true);
		UUID oldCardFront = CampaignTestData.storedFile(jdbc, closedLongAgo);
		UUID oldCardBack = CampaignTestData.storedFile(jdbc, closedLongAgo);
		UUID oldCard = CampaignTestData.document(jdbc, "CITIZEN_CARD", "USER", closedLongAgo, fleet, oldCardFront, oldCardBack);
		UUID recentCard = identityCard(closedRecently, fleet);
		UUID activeCard = identityCard(driver, fleet);
		UUID vehicle = jdbc.queryForObject("SELECT vehicle_id FROM campaign_vehicle WHERE id = ?", UUID.class, oldParticipation);
		UUID registration = CampaignTestData.document(jdbc, "VEHICLE_REGISTRATION", "VEHICLE", vehicle, fleet,
				CampaignTestData.storedFile(jdbc, closedLongAgo), CampaignTestData.storedFile(jdbc, closedLongAgo));

		retention.purge();

		assertThat(count("SELECT count(*) FROM gps_point WHERE campaign_vehicle_id = ?", oldParticipation)).isZero();
		assertThat(count("SELECT count(*) FROM gps_point WHERE campaign_vehicle_id = ?", recentParticipation)).isOne();
		assertThat(count("SELECT count(*) FROM campaign_vehicle_km_daily WHERE campaign_vehicle_id = ?", oldParticipation)).isOne();

		assertThat(count("SELECT count(*) FROM photo WHERE id = ?", oldInstallPhoto)).isZero();
		assertThat(count("SELECT count(*) FROM stored_file WHERE id = ?", oldPhotoFile)).isZero();
		assertThat(count("SELECT count(*) FROM photo WHERE id = ?", oldDamagePhoto)).isOne();
		assertThat(count("SELECT count(*) FROM photo WHERE id = ?", recentPhoto)).isOne();
		verify(storage).discard("privado", CampaignTestData.objectKey(oldPhotoFile));

		assertThat(count("SELECT count(*) FROM document WHERE id = ?", oldCard)).isZero();
		assertThat(count("SELECT count(*) FROM stored_file WHERE id IN (?, ?)", oldCardFront, oldCardBack)).isZero();
		verify(storage).discard("privado", CampaignTestData.objectKey(oldCardFront));
		verify(storage).discard("privado", CampaignTestData.objectKey(oldCardBack));
		assertThat(count("SELECT count(*) FROM document WHERE id IN (?, ?, ?)", recentCard, activeCard, registration)).isEqualTo(3);
		verify(storage, never()).discard(eq("privado"), eq(CampaignTestData.objectKey(jdbc.queryForObject(
				"SELECT front_file_id FROM document WHERE id = ?", UUID.class, activeCard))));
	}

	private long count(String sql, Object... args) {
		return jdbc.queryForObject(sql, Long.class, args);
	}

	private UUID identityCard(UUID userId, UUID organizationId) {
		return CampaignTestData.document(jdbc, "CITIZEN_CARD", "USER", userId, organizationId, CampaignTestData.storedFile(jdbc, userId),
				CampaignTestData.storedFile(jdbc, userId));
	}

	private void gpsPoint(UUID participation, UUID driver) {
		jdbc.update("INSERT INTO gps_point (campaign_vehicle_id, user_id, recorded_at, latitude, longitude, accuracy_m, accepted) "
				+ "VALUES (?, ?, now(), 38.72, -9.14, 10, true)", participation, driver);
	}

	private UUID device(UUID userId) {
		UUID id = UUID.randomUUID();
		jdbc.update("INSERT INTO capture_device (id, user_id, platform, public_key_jwk, key_thumbprint) VALUES (?, ?, 'ANDROID', '{}'::jsonb, ?)",
				id, userId, UUID.randomUUID().toString().replace("-", ""));
		return id;
	}

	private UUID photo(UUID participation, String kind, UUID device, UUID takenBy) {
		UUID id = UUID.randomUUID();
		UUID file = CampaignTestData.storedFile(jdbc, takenBy);
		jdbc.update("INSERT INTO photo (id, campaign_vehicle_id, kind, angle, file_id, file_url, sha256, nonce, captured_at, signature, device_id, taken_by) "
						+ "VALUES (?, ?, ?, 'FRONT', ?, ?, ?, ?, now(), 'assinatura', ?, ?)",
				id, participation, kind, file, "https://ficheiros.test/" + file + ".jpg", "b".repeat(64), UUID.randomUUID().toString(), device, takenBy);
		return id;
	}

	private UUID organization(OrganizationType type) {
		return transactions.execute(status -> organizations.saveAndFlush(Organization.register(type, "Conta " + suffix(), TaxNumber.of(validTaxNumber()),
				EmailAddress.of("conta." + suffix() + "@exemplo.pt"))).getId());
	}

	private UUID member(UUID organizationId, boolean closed) {
		return transactions.execute(status -> {
			User user = new User(organizationId, "Motorista", EmailAddress.of("motorista." + suffix() + "@exemplo.pt"), Set.of(UserRole.FLEET_DRIVER));
			if (closed) {
				user.close();
			}
			return users.saveAndFlush(user).getId();
		});
	}

	private static String suffix() {
		return UUID.randomUUID().toString().substring(0, 8);
	}

	private static String validTaxNumber() {
		String base = "5" + String.format("%07d", ThreadLocalRandom.current().nextInt(10_000_000));
		int sum = 0;
		for (int position = 0; position < 8; position++) {
			sum += Character.getNumericValue(base.charAt(position)) * (9 - position);
		}
		return base + (11 - sum % 11) % 11 % 10;
	}

}
