package com.luis_jsx.bistro_360.reservation.domain;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ReservationTableRepository extends JpaRepository<ReservationTable, ReservationTableId> {

	List<ReservationTable> findByReservationId(Long reservationId);

	@Query("""
			select t from ReservationTable t
			where t.reservationId in :reservationIds
			""")
	List<ReservationTable> findByReservationIds(@Param("reservationIds") List<Long> reservationIds);

	void deleteByReservationId(Long reservationId);
}
