package com.br.backend.viamedia.campaign.dto;

import com.br.backend.viamedia.campaign.enums.ZoneScope;

import java.util.UUID;
import lombok.Data;

/**
 * Vagas de uma zona da campanha no painel (T-02.03): contratadas e quantos carros estão reservados, confirmados, instalados, ativos, por confirmar, que faltaram ou foram libertados.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 15/12/2026
 */
@Data
public class ZoneSlotsRowDto {

	private UUID zoneId;

	private ZoneScope scope;

	private String district;

	private String municipality;

	private String label;

	private int contracted;

	private int reserved;

	private int confirmed;

	private int installed;

	private int active;

	private int pending;

	private int noShows;

	private int released;

}
