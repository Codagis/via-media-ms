package com.br.backend.viamedia.campaign.dto;

import com.br.backend.viamedia.campaign.enums.CampaignVehicleStatus;
import com.br.backend.viamedia.campaign.enums.ConfirmationAnswer;
import com.br.backend.viamedia.commons.enums.VehicleCategory;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;
import lombok.Data;

/**
 * Carro de uma campanha visto pela empresa de publicidade: matrícula, categoria, zona, estado, marcação, confirmação e quilómetros, nunca o nome nem o contacto do motorista.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 15/12/2026
 */
@Data
public class CampaignVehicleRowDto {

	private UUID id;

	private String plate;

	private String vehicleLabel;

	private VehicleCategory category;

	private UUID zoneId;

	private String zone;

	private CampaignVehicleStatus status;

	private Instant statusChangedAt;

	private boolean byFleet;

	private LocalDate slotDate;

	private LocalTime slotTime;

	private String slotLocation;

	private Instant confirmationRequestedAt;

	private ConfirmationAnswer confirmationAnswer;

	private Instant confirmationAnsweredAt;

	private Instant installedAt;

	private Instant removedAt;

	private BigDecimal kmTotal;

	private boolean openIncident;

}
