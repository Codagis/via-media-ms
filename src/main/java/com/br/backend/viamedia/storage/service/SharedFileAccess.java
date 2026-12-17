package com.br.backend.viamedia.storage.service;

import com.br.backend.viamedia.security.authentication.AuthenticatedUser;

import java.util.UUID;

/**
 * Regra com que um módulo partilha ficheiros com quem não os enviou (por exemplo, os anexos de uma conversa). O módulo
 * dono da partilha implementa-a e {@link FileAccessService} consulta todas: basta uma aceitar para a pessoa ler o
 * ficheiro. Só pode aceitar ficheiros ligados a algo que a pessoa já pode ver.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 17/12/2026
 */
public interface SharedFileAccess {

	boolean isSharedWith(UUID fileId, AuthenticatedUser reader);

}
