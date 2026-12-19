package com.br.backend.viamedia.identity.dto;

import com.br.backend.viamedia.organization.dto.AgencyInstallerDto;

/**
 * Resultado do registo de um instalador pelo NIF (T-02.06): ou o instalador que já existia e foi ligado à empresa de
 * publicidade ({@code linked}), ou o convite criado para um instalador novo ({@code invite}) com o caminho do link de
 * ativação ({@code activationPath}), que só se mostra nesta resposta.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 19/12/2026
 */
public record InstallerRegistrationDto(AgencyInstallerDto linked, InstallerInviteDto invite, String activationPath) {
}
