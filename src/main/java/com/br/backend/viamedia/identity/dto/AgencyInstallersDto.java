package com.br.backend.viamedia.identity.dto;

import com.br.backend.viamedia.organization.dto.AgencyInstallerDto;

import java.util.List;

/**
 * Instaladores da empresa de publicidade (T-02.06): os que já trabalham com ela e os convites ainda por aceitar.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 19/12/2026
 */
public record AgencyInstallersDto(List<AgencyInstallerDto> linked, List<InstallerInviteDto> invites) {
}
