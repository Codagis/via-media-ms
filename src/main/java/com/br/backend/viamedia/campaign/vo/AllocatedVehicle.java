package com.br.backend.viamedia.campaign.vo;

import com.br.backend.viamedia.commons.validation.DomainGuard;
import com.br.backend.viamedia.commons.enums.VehicleCategory;
import com.br.backend.viamedia.commons.vo.LicensePlate;
import jakarta.persistence.AttributeOverride;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.Embedded;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;

import java.util.UUID;

/**
 * Fotografia do veículo alocado a uma campanha: o veículo, a matrícula, a descrição e a categoria com
 * que entrou. Mantém o histórico correto mesmo que o veículo mude depois.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Embeddable
public record AllocatedVehicle(
		@Column(name = "vehicle_id") UUID vehicleId,
		@Embedded
		@AttributeOverride(name = "value", column = @Column(name = "plate", length = 8))
		LicensePlate plate,
		@Column(name = "vehicle_label", length = 150) String label,
		@Enumerated(EnumType.STRING) @Column(name = "category", length = 10) VehicleCategory category) {

	public AllocatedVehicle {
		DomainGuard.notNull(vehicleId, "O veículo");
		DomainGuard.notNull(plate, "A matrícula");
		label = DomainGuard.maxLength(label, 150, "A descrição do veículo");
		DomainGuard.notNull(category, "A categoria");
	}

}
