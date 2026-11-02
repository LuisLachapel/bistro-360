package com.luis_jsx.bistro_360.reservation.domain;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

import com.luis_jsx.bistro_360.reservation.domain.exception.HoldExpiredException;
import com.luis_jsx.bistro_360.reservation.domain.exception.ReservationTransitionException;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

@Entity
@Table(name = "reservation")
public class Reservation {

	public enum Status {
		PENDING, CONFIRMED, SEATED, COMPLETED, CANCELLED, NO_SHOW;

		public boolean isSeatTarget() {
			return this == PENDING || this == CONFIRMED;
		}

		public boolean isCancellable() {
			return this == PENDING || this == CONFIRMED;
		}
	}

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, length = 10, unique = true)
	private String code;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "customer_id", nullable = false)
	private Customer customer;

	@Column(name = "reservation_date", nullable = false)
	private LocalDate reservationDate;

	@Column(name = "start_time", nullable = false)
	private LocalTime startTime;

	@Column(name = "end_time", nullable = false)
	private LocalTime endTime;

	@Column(name = "crosses_midnight", nullable = false)
	private boolean crossesMidnight;

	@Column(name = "party_size", nullable = false, columnDefinition = "SMALLINT UNSIGNED")
	private Integer partySize;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private Status status;

	@Column(length = 500)
	private String notes;

	@Column(name = "hold_expires_at")
	private LocalDateTime holdExpiresAt;

	@Column(name = "cancelled_at")
	private LocalDateTime cancelledAt;

	@Column(name = "created_at", nullable = false)
	private LocalDateTime createdAt;

	@Column(name = "updated_at", nullable = false)
	private LocalDateTime updatedAt;

	@Version
	@Column(nullable = false)
	private Integer version;

	protected Reservation() {
	}

	public static Reservation createPublic(String code, Customer customer, LocalDate date, LocalTime start,
			LocalTime end, boolean crossesMidnight, Integer partySize, String notes, Duration hold,
			LocalDateTime now) {
		Reservation reservation = new Reservation();
		reservation.code = code;
		reservation.customer = customer;
		reservation.reservationDate = date;
		reservation.startTime = start;
		reservation.endTime = end;
		reservation.crossesMidnight = crossesMidnight;
		reservation.partySize = partySize;
		reservation.notes = notes;
		reservation.status = Status.PENDING;
		reservation.holdExpiresAt = hold == null ? null : now.plus(hold);
		reservation.createdAt = now;
		reservation.updatedAt = now;
		return reservation;
	}

	public static Reservation createManual(String code, Customer customer, LocalDate date, LocalTime start,
			LocalTime end, boolean crossesMidnight, Integer partySize, String notes, LocalDateTime now) {
		Reservation reservation = createPublic(code, customer, date, start, end, crossesMidnight,
				partySize, notes, null, now);
		reservation.status = Status.CONFIRMED;
		return reservation;
	}

	// --- Máquina de estados ---

	public void confirm(LocalDateTime now) {
		assertTransition(Status.PENDING, Status.CONFIRMED);
		this.status = Status.CONFIRMED;
		this.updatedAt = now;
	}

	/**
	 * Sienta la reserva. Para `PENDING` exige hold vigente; un hold vencido lanza
	 * `HoldExpiredException` antes de que el job lo cancele.
	 */
	public void seat(LocalDateTime now) {
		if (status == Status.PENDING && isHoldExpired(now)) {
			throw new HoldExpiredException();
		}
		if (!status.isSeatTarget()) {
			throw new ReservationTransitionException("No se puede sentar una reservación en estado " + status);
		}
		this.status = Status.SEATED;
		this.updatedAt = now;
	}

	public void complete(LocalDateTime now) {
		assertTransition(Status.SEATED, Status.COMPLETED);
		this.status = Status.COMPLETED;
		this.updatedAt = now;
	}

	public void noShow(LocalDateTime now) {
		if (!status.isSeatTarget()) {
			throw new ReservationTransitionException(
					"No se puede marcar no-show desde el estado " + status);
		}
		this.status = Status.NO_SHOW;
		this.updatedAt = now;
	}

	public void cancel(LocalDateTime now) {
		if (!status.isCancellable()) {
			throw new ReservationTransitionException(
					"No se puede cancelar una reservación en estado " + status);
		}
		this.status = Status.CANCELLED;
		this.cancelledAt = now;
		this.updatedAt = now;
	}

	public void replaceDetails(LocalDateTime now, LocalDate date, LocalTime start, LocalTime end,
			boolean crossesMidnight, Integer partySize, String notes) {
		this.reservationDate = date;
		this.startTime = start;
		this.endTime = end;
		this.crossesMidnight = crossesMidnight;
		this.partySize = partySize;
		this.notes = notes;
		this.updatedAt = now;
	}

	public boolean isHoldExpired(LocalDateTime now) {
		return status == Status.PENDING && holdExpiresAt != null && holdExpiresAt.isBefore(now);
	}

	private void assertTransition(Status from, Status target) {
		if (this.status != from) {
			throw new ReservationTransitionException(
					"No se puede transicionar de " + this.status + " a " + target);
		}
	}

	public Long getId() {
		return id;
	}

	public String getCode() {
		return code;
	}

	public Customer getCustomer() {
		return customer;
	}

	public LocalDate getReservationDate() {
		return reservationDate;
	}

	public LocalTime getStartTime() {
		return startTime;
	}

	public LocalTime getEndTime() {
		return endTime;
	}

	public boolean isCrossesMidnight() {
		return crossesMidnight;
	}

	public Integer getPartySize() {
		return partySize;
	}

	public Status getStatus() {
		return status;
	}

	public String getNotes() {
		return notes;
	}

	public LocalDateTime getHoldExpiresAt() {
		return holdExpiresAt;
	}

	public LocalDateTime getCancelledAt() {
		return cancelledAt;
	}

	public LocalDateTime getCreatedAt() {
		return createdAt;
	}

	public LocalDateTime getUpdatedAt() {
		return updatedAt;
	}

	public Integer getVersion() {
		return version;
	}
}
