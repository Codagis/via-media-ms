package com.br.backend.viamedia.commons.entity;

import java.security.SecureRandom;
import java.util.UUID;

/**
 * Gerador de identificadores UUID versão 7 (RFC 9562): os primeiros 48 bits são o instante em
 * milissegundos, o que mantém as chaves ordenadas no tempo e os índices B-tree compactos.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
public final class UuidV7 {

	private static final SecureRandom RANDOM = new SecureRandom();

	private static final long TIMESTAMP_MASK = 0xFFFF_FFFF_FFFFL;

	private static final long VERSION_BITS = 0x7000L;

	private static final long VARIANT_MASK = 0x3FFF_FFFF_FFFF_FFFFL;

	private static final long VARIANT_BITS = 0x8000_0000_0000_0000L;

	private static final int RANDOM_A_BOUND = 1 << 12;

	private UuidV7() {
	}

	public static UUID next() {
		long timestamp = System.currentTimeMillis() & TIMESTAMP_MASK;
		long mostSignificant = (timestamp << 16) | VERSION_BITS | RANDOM.nextInt(RANDOM_A_BOUND);
		long leastSignificant = (RANDOM.nextLong() & VARIANT_MASK) | VARIANT_BITS;
		return new UUID(mostSignificant, leastSignificant);
	}

}
