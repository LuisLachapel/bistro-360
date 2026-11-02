package com.luis_jsx.bistro_360.reservation.domain;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ReservationSlotRepository extends JpaRepository<ReservationSlot, Long> {

	List<ReservationSlot> findByReservationIdAndReleasedAtIsNull(Long reservationId);

	@Modifying
	@Query("""
			update ReservationSlot s
			set s.releasedAt = :releasedAt
			where s.reservation.id = :reservationId
				and s.releasedAt is null
			""")
	int releaseActiveByReservationId(@Param("reservationId") Long reservationId,
			@Param("releasedAt") LocalDateTime releasedAt);

	@Query("""
			select s.tableId, s.slotDate, s.slotStart
			from ReservationSlot s
			where s.tableId in :tableIds
				and s.slotDate in :dates
				and s.releasedAt is null
			""")
	List<Object[]> findActiveWindowsByTableIdsAndDates(@Param("tableIds") List<Long> tableIds,
			@Param("dates") List<LocalDate> dates);

	@Query("""
			select s from ReservationSlot s
			where s.tableId = :tableId and s.releasedAt is null
			""")
	List<ReservationSlot> findActiveByTableId(@Param("tableId") Long tableId);

	Optional<ReservationSlot> findById(Long id);
}
