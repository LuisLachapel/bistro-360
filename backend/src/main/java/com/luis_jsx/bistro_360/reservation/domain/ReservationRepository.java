package com.luis_jsx.bistro_360.reservation.domain;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;

public interface ReservationRepository extends JpaRepository<Reservation, Long> {

	Optional<Reservation> findByCode(String code);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("""
			select r from Reservation r
			where r.id = :id
			""")
	Optional<Reservation> lockById(@Param("id") Long id);

	@Query(value = """
			select r from Reservation r
			where (:date is null or r.reservationDate = :date)
				and (:status is null or r.status = :status)
				and (:customerId is null or r.customer.id = :customerId)
				and (:tableId is null or exists (
					select lt from ReservationTable lt
					where lt.reservationId = r.id
						and lt.tableId = :tableId
				))
			""", countQuery = """
			select count(r) from Reservation r
			where (:date is null or r.reservationDate = :date)
				and (:status is null or r.status = :status)
				and (:customerId is null or r.customer.id = :customerId)
				and (:tableId is null or exists (
					select lt from ReservationTable lt
					where lt.reservationId = r.id
						and lt.tableId = :tableId
				))
			""")
	Page<Reservation> searchAdmin(@Param("date") LocalDate date,
			@Param("status") Reservation.Status status, @Param("tableId") Long tableId,
			@Param("customerId") Long customerId, Pageable pageable);

	@Modifying
	@Query("""
			update Reservation r
			set r.status = com.luis_jsx.bistro_360.reservation.domain.Reservation.Status.CANCELLED,
				r.cancelledAt = :now,
				r.updatedAt = :now
			where r.id = :id
			""")
	int cancelExpiredHold(@Param("id") Long id, @Param("now") LocalDateTime now);

	@Query("""
			select r from Reservation r
			where r.status = com.luis_jsx.bistro_360.reservation.domain.Reservation.Status.PENDING
				and r.holdExpiresAt < :now
			""")
	List<Reservation> findExpiredPendingHolds(@Param("now") LocalDateTime now);

	long countByCustomerId(Long customerId);
}
