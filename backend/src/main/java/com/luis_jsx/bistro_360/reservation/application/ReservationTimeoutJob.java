package com.luis_jsx.bistro_360.reservation.application;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.luis_jsx.bistro_360.reservation.domain.Reservation;
import com.luis_jsx.bistro_360.reservation.domain.ReservationRepository;
import com.luis_jsx.bistro_360.reservation.domain.ReservationSlotRepository;
import com.luis_jsx.bistro_360.reservation.domain.IdempotencyKeyRepository;

/**
 * Barrido de vencidos: cancela `PENDING` con `hold_expires_at` ya pasado
 * (slots y ocupación liberados) y purga `idempotency_key` vencidas. El método
 * `sweep` es público para dispararlo manualmente en pruebas; el intervalo es
 * configurable y largo en `application-test`.
 */
@Service
public class ReservationTimeoutJob {

	public static final String SWEEP_INTERVAL_PROPERTY = "${app.reservation-sweep-interval-ms:60000}";

	private final ReservationRepository reservationRepository;
	private final ReservationSlotRepository slotRepository;
	private final com.luis_jsx.bistro_360.dining.domain.TableOccupancyRepository occupancyRepository;
	private final IdempotencyKeyRepository idempotencyKeyRepository;

	public ReservationTimeoutJob(ReservationRepository reservationRepository,
			ReservationSlotRepository slotRepository,
			com.luis_jsx.bistro_360.dining.domain.TableOccupancyRepository occupancyRepository,
			IdempotencyKeyRepository idempotencyKeyRepository) {
		this.reservationRepository = reservationRepository;
		this.slotRepository = slotRepository;
		this.occupancyRepository = occupancyRepository;
		this.idempotencyKeyRepository = idempotencyKeyRepository;
	}

	@Transactional
	@Scheduled(fixedDelayString = SWEEP_INTERVAL_PROPERTY)
	public void scheduled() {
		sweep(LocalDateTime.now());
	}

	/** Disparo manual para pruebas. */
	@Transactional
	public int sweep(LocalDateTime now) {
		int cancelled = 0;
		List<Reservation> expired = reservationRepository.findExpiredPendingHolds(now);
		for (Reservation reservation : expired) {
			reservationRepository.cancelExpiredHold(reservation.getId(), now);
			slotRepository.releaseActiveByReservationId(reservation.getId(), now);
			occupancyRepository.releaseActiveByReservationId(reservation.getId(), now);
			cancelled++;
		}
		idempotencyKeyRepository.deleteExpired(now);
		return cancelled;
	}
}
