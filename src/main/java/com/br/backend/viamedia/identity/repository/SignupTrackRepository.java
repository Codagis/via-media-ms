package com.br.backend.viamedia.identity.repository;

import com.br.backend.viamedia.identity.entity.SignupTrack;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

/**
 * Repositório dos registos anónimos do funil de cadastro.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 08/12/2026
 */
public interface SignupTrackRepository extends JpaRepository<SignupTrack, UUID> {
}
