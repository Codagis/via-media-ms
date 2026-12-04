package com.br.backend.viamedia;

import com.br.backend.viamedia.campaign.entity.Campaign;
import com.br.backend.viamedia.campaign.entity.CampaignVehicle;
import com.br.backend.viamedia.campaign.entity.CampaignZone;
import com.br.backend.viamedia.campaign.entity.Offer;
import com.br.backend.viamedia.campaign.enums.ApplicationType;
import com.br.backend.viamedia.campaign.enums.CampaignAudience;
import com.br.backend.viamedia.campaign.enums.PaymentResponsibility;
import com.br.backend.viamedia.campaign.enums.VinylSize;
import com.br.backend.viamedia.campaign.enums.ZoneScope;
import com.br.backend.viamedia.campaign.vo.AdvertiserIdentity;
import com.br.backend.viamedia.campaign.vo.AllocatedVehicle;
import com.br.backend.viamedia.campaign.vo.ParticipantPayment;
import com.br.backend.viamedia.campaign.vo.VinylApplication;
import com.br.backend.viamedia.commons.enums.VehicleCategory;
import com.br.backend.viamedia.commons.vo.DateRange;
import com.br.backend.viamedia.commons.vo.EmailAddress;
import com.br.backend.viamedia.commons.vo.LicensePlate;
import com.br.backend.viamedia.commons.vo.Locality;
import com.br.backend.viamedia.commons.vo.Money;
import com.br.backend.viamedia.commons.vo.ScheduledPlace;
import com.br.backend.viamedia.commons.vo.Sha256Digest;
import com.br.backend.viamedia.commons.vo.TaxNumber;
import com.br.backend.viamedia.fleet.entity.Vehicle;
import com.br.backend.viamedia.fleet.vo.VehicleSpecification;
import com.br.backend.viamedia.identity.entity.User;
import com.br.backend.viamedia.identity.enums.UserRole;
import com.br.backend.viamedia.organization.entity.Organization;
import com.br.backend.viamedia.organization.enums.DamagePolicy;
import com.br.backend.viamedia.organization.enums.OrganizationType;
import com.br.backend.viamedia.storage.entity.StoredFile;
import com.br.backend.viamedia.storage.enums.FileVisibility;
import com.br.backend.viamedia.storage.enums.StorageProvider;
import com.br.backend.viamedia.storage.vo.FileMetadata;
import com.br.backend.viamedia.storage.vo.StorageLocation;
import com.br.backend.viamedia.support.PostgresTestSupport;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Testes de integração do modelo de dados: garantem que os value objects, os tipos especiais
 * (jsonb, arrays, coleções), as referências a ficheiros na nuvem e as regras da base de dados funcionam
 * contra o PostgreSQL real.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@SpringBootTest
@Transactional
class SchemaPersistenceTests extends PostgresTestSupport {

	private static final String AGENCY_NIF = "500000000";

	private static final String FLEET_NIF = "501000003";

	@Autowired
	EntityManager entityManager;

	@Autowired
	JdbcTemplate jdbc;

	@Test
	void seedsReferenceData() {
		assertThat(count("select count(*) from service_plan")).isEqualTo(3);
		assertThat(count("select count(*) from team_role where built_in")).isEqualTo(3);
		assertThat(count("select count(*) from pricing_rule_set where active")).isEqualTo(1);
		assertThat(count("select count(*) from alert_template")).isEqualTo(2);
	}

	@Test
	void persistsValueObjectsCollectionsAndCloudFileLinks() {
		Organization agency = organization(OrganizationType.AGENCY, AGENCY_NIF);
		StoredFile logo = storedFile();
		User user = new User(agency.getId(), "Ana Costa", EmailAddress.of("Ana.Costa@Example.pt"), EnumSet.of(UserRole.AGENCY_ADMIN));
		entityManager.persist(user);
		Campaign campaign = campaign(agency);
		campaign.describe("Condições", logo.reference(), null);
		flushAndClear();

		Campaign loaded = entityManager.find(Campaign.class, campaign.getId());
		assertThat(loaded.categories()).containsExactlyInAnyOrder(VehicleCategory.STANDARD, VehicleCategory.GREEN);
		assertThat(loaded.getVinyl().installRuleList()).containsExactly("Lavar o carro", "Sem película");
		assertThat(loaded.getLogo().url()).isEqualTo(logo.getLocation().url());
		assertThat(loaded.zones()).singleElement().satisfies(zone -> assertThat(zone.excludedMunicipalities()).containsExactly("Sintra"));
		assertThat(loaded.getPayment().monthlyAmount()).isEqualTo(Money.euros("120"));
		assertThat(entityManager.find(User.class, user.getId()).getEmail().value()).isEqualTo("ana.costa@example.pt");
	}

	@Test
	void refusesDuplicatedEmailIgnoringCase() {
		Organization agency = organization(OrganizationType.AGENCY, AGENCY_NIF);
		entityManager.persist(new User(agency.getId(), "Ana", EmailAddress.of("ana@example.pt"), EnumSet.of(UserRole.AGENCY_USER)));
		entityManager.flush();
		jdbc.update("update \"user\" set email = upper(email)");
		entityManager.persist(new User(agency.getId(), "Outra", EmailAddress.of("ana@example.pt"), EnumSet.of(UserRole.AGENCY_USER)));
		assertThatThrownBy(entityManager::flush).isInstanceOf(RuntimeException.class);
	}

	@Test
	void refusesDoubleBookingOfAVehicle() {
		Organization agency = organization(OrganizationType.AGENCY, AGENCY_NIF);
		Organization fleet = organization(OrganizationType.FLEET, FLEET_NIF);
		Vehicle vehicle = new Vehicle(fleet.getId(), LicensePlate.of("aa00aa"), new VehicleSpecification("Toyota", "Corolla", (short) 2022, "Sedan"),
				Locality.of("Lisboa", "Lisboa"));
		entityManager.persist(vehicle);
		Campaign first = campaign(agency);
		Campaign second = campaign(agency);
		entityManager.flush();

		book(first, fleet, vehicle, DateRange.of(LocalDate.of(2027, 1, 1), LocalDate.of(2027, 3, 31)));
		entityManager.flush();
		book(second, fleet, vehicle, DateRange.of(LocalDate.of(2027, 3, 15), LocalDate.of(2027, 6, 30)));
		assertThatThrownBy(entityManager::flush).hasMessageContaining("ex_campaign_vehicle_no_double_booking");
	}

	@Test
	void auditTrailIsAppendOnly() {
		String hash = "a".repeat(64);
		jdbc.update("insert into audit_entry (actor, action, resource, prev_hash, hash) values ('sistema', 'TEST', 'x', ?, ?)", "0".repeat(64), hash);
		assertThatThrownBy(() -> jdbc.update("update audit_entry set actor = 'outro' where hash = ?", hash))
				.isInstanceOf(DataIntegrityViolationException.class)
				.rootCause().hasMessageContaining("só de inserção");
	}

	private Integer count(String sql) {
		return jdbc.queryForObject(sql, Integer.class);
	}

	private void flushAndClear() {
		entityManager.flush();
		entityManager.clear();
	}

	private Organization organization(OrganizationType type, String nif) {
		Organization organization = Organization.register(type, "Conta " + nif, TaxNumber.of(nif), EmailAddress.of(nif + "@example.pt"));
		entityManager.persist(organization);
		return organization;
	}

	private StoredFile storedFile() {
		StorageLocation location = new StorageLocation(StorageProvider.CLOUDFLARE_R2, "via-media-public", "logos/marca.png",
				"https://cdn.viamedia.pt/logos/marca.png", FileVisibility.PUBLIC);
		FileMetadata metadata = new FileMetadata("marca.png", "image/png", 2048L, Sha256Digest.of("b".repeat(64)));
		StoredFile file = new StoredFile(location, metadata, null);
		entityManager.persist(file);
		return file;
	}

	private Campaign campaign(Organization agency) {
		Campaign campaign = new Campaign(agency.getId(), new AdvertiserIdentity(null, "Marca"), "Campanha de teste",
				DateRange.of(LocalDate.of(2027, 1, 1), LocalDate.of(2027, 3, 31)), 10,
				ParticipantPayment.monthly(Money.euros("120"), Money.euros("360"), (short) 10, PaymentResponsibility.AGENCY),
				new VinylApplication(VinylSize.MEDIUM, null, null, new String[] { "Lavar o carro", "Sem película" }, DamagePolicy.DO_NOT_APPLY),
				ScheduledPlace.of(LocalDate.of(2026, 12, 28), LocalTime.of(9, 0), "Oficina, Lisboa"));
		campaign.target(EnumSet.of(VehicleCategory.STANDARD, VehicleCategory.GREEN), Set.of(ApplicationType.FRONT_DOORS), CampaignAudience.ALL);
		campaign.addZone(ZoneScope.DISTRICT, "Lisboa", null, 10, List.of("Sintra"));
		entityManager.persist(campaign);
		return campaign;
	}

	private void book(Campaign campaign, Organization fleet, Vehicle vehicle, DateRange booking) {
		Offer offer = new Offer(campaign.getId(), fleet.getId(), 1);
		entityManager.persist(offer);
		CampaignZone zone = campaign.zones().getFirst();
		AllocatedVehicle allocated = new AllocatedVehicle(vehicle.getId(), vehicle.getPlate(), vehicle.getSpecification().label(), VehicleCategory.STANDARD);
		CampaignVehicle reservation = new CampaignVehicle(offer, allocated, zone, ScheduledPlace.of(booking.startsOn(), LocalTime.of(9, 0), "Oficina"),
				booking, DamagePolicy.DO_NOT_APPLY, true, false);
		entityManager.persist(reservation);
	}

}
