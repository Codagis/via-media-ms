package com.br.backend.viamedia.support;

import org.springframework.jdbc.core.JdbcTemplate;

import java.sql.Date;
import java.time.LocalDate;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Dados de teste em SQL para o que ainda não tem endpoints: campanhas, participações de carros, ficheiros e documentos.
 * Só os campos obrigatórios, com valores válidos.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 10/12/2026
 */
public final class CampaignTestData {

	private CampaignTestData() {
	}

	public static UUID campaign(JdbcTemplate jdbc, UUID agencyOrgId, String status, LocalDate endsOn) {
		UUID id = UUID.randomUUID();
		LocalDate startsOn = endsOn.minusDays(30);
		jdbc.update("INSERT INTO campaign (id, agency_org_id, advertiser_name, title, monthly_amount, amount_per_vehicle, payment_plan_kind, payment_by, "
						+ "payment_date, starts_on, ends_on, vehicles_required, vinyl_size, damage_policy, installation_date, installation_time, "
						+ "installation_location, status) VALUES (?, ?, 'Marca de teste', 'Campanha de teste', 100, 100, 'SINGLE', 'VIA_MEDIA', ?, ?, ?, 1, "
						+ "'SMALL', 'DO_NOT_APPLY', ?, '10:00', 'Lisboa', ?)",
				id, agencyOrgId, Date.valueOf(endsOn), Date.valueOf(startsOn), Date.valueOf(endsOn), Date.valueOf(startsOn), status);
		return id;
	}

	public static UUID participation(JdbcTemplate jdbc, UUID campaignId, UUID organizationId, UUID driverId, String status) {
		jdbc.update("INSERT INTO campaign_zone (id, campaign_id, scope, vehicles) VALUES (?, ?, 'NATIONAL', 1) ON CONFLICT DO NOTHING", UUID.randomUUID(), campaignId);
		UUID zone = jdbc.queryForObject("SELECT id FROM campaign_zone WHERE campaign_id = ?", UUID.class, campaignId);
		UUID offer = UUID.randomUUID();
		jdbc.update("INSERT INTO offer (id, campaign_id, organization_id, vehicles_offered) VALUES (?, ?, ?, 1)", offer, campaignId, organizationId);
		UUID vehicle = UUID.randomUUID();
		String plate = plate();
		jdbc.update("INSERT INTO vehicle (id, owner_org_id, plate, brand, model, manufacture_year, body_type, district, municipality) "
				+ "VALUES (?, ?, ?, 'Toyota', 'Corolla', 2022, 'SEDAN', 'Lisboa', 'Lisboa')", vehicle, organizationId, plate);
		UUID participation = UUID.randomUUID();
		jdbc.update("INSERT INTO campaign_vehicle (id, campaign_id, offer_id, organization_id, vehicle_id, plate, vehicle_label, category, zone_id, driver_id, "
						+ "status, status_changed_at, damage_policy, slot_date, slot_time, slot_location, booked_from, booked_to) "
						+ "SELECT ?, cmp.id, ?, ?, ?, ?, 'Toyota Corolla', 'STANDARD', ?, ?, ?, now(), 'DO_NOT_APPLY', cmp.installation_date, '10:00', 'Lisboa', "
						+ "cmp.starts_on, cmp.ends_on FROM campaign cmp WHERE cmp.id = ?",
				participation, offer, organizationId, vehicle, plate, zone, driverId, status, campaignId);
		return participation;
	}

	public static UUID storedFile(JdbcTemplate jdbc, UUID uploadedBy) {
		UUID id = UUID.randomUUID();
		jdbc.update("INSERT INTO stored_file (id, provider, bucket, object_key, url, visibility, original_name, content_type, size_bytes, sha256, uploaded_by, status) "
				+ "VALUES (?, 'CLOUDFLARE_R2', 'privado', ?, ?, 'PRIVATE', 'documento.pdf', 'application/pdf', 10, ?, ?, 'READY')", id, objectKey(id),
				"https://ficheiros.test/" + id + ".pdf", "a".repeat(64), uploadedBy);
		return id;
	}

	public static String objectKey(UUID fileId) {
		return "testes/" + fileId + ".pdf";
	}

	public static UUID document(JdbcTemplate jdbc, String kind, String ownerType, UUID ownerId, UUID organizationId, UUID front, UUID back) {
		UUID id = UUID.randomUUID();
		jdbc.update("INSERT INTO document (id, owner_type, owner_id, organization_id, kind, front_file_id, front_url, back_file_id, back_url) "
						+ "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)",
				id, ownerType, ownerId, organizationId, kind, front, "https://ficheiros.test/" + front + ".pdf", back, "https://ficheiros.test/" + back + ".pdf");
		return id;
	}

	private static String plate() {
		ThreadLocalRandom random = ThreadLocalRandom.current();
		return "" + (char) ('A' + random.nextInt(26)) + (char) ('A' + random.nextInt(26)) + "-" + String.format("%02d", random.nextInt(100)) + "-"
				+ (char) ('A' + random.nextInt(26)) + (char) ('A' + random.nextInt(26));
	}

}
