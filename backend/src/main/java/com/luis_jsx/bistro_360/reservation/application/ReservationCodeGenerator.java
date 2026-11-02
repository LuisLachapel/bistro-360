package com.luis_jsx.bistro_360.reservation.application;

import java.security.SecureRandom;

/**
 * Códigos de reserva de 10 caracteres con `SecureRandom` sobre un alfabeto sin
 * ambigüedades (sin 0/O, 1/I). El `UNIQUE (code)` de la tabla es el árbitro; el
 * llamador reintenta ante colisión.
 */
public final class ReservationCodeGenerator {

	private static final String ALPHABET = "23456789ABCDEFGHJKMNPQRSTUVWXYZ";
	private static final int LENGTH = 10;
	private static final SecureRandom RANDOM = new SecureRandom();

	private ReservationCodeGenerator() {
	}

	public static String next() {
		StringBuilder code = new StringBuilder(LENGTH);
		for (int i = 0; i < LENGTH; i++) {
			code.append(ALPHABET.charAt(RANDOM.nextInt(ALPHABET.length())));
		}
		return code.toString();
	}
}
