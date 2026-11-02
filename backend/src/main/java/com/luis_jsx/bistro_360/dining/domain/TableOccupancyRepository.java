package com.luis_jsx.bistro_360.dining.domain;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TableOccupancyRepository extends JpaRepository<TableOccupancy, Long> {

	Optional<TableOccupancy> findFirstByTable_IdAndReleasedAtIsNullOrderBySeatedAtDesc(Long tableId);

	boolean existsByTable_IdAndReleasedAtIsNull(Long tableId);

	Page<TableOccupancy> findByTable_IdOrderBySeatedAtDesc(Long tableId, Pageable pageable);

	@Query("""
			select o from TableOccupancy o
			where o.table.id = :tableId
			order by o.seatedAt desc
			""")
	List<TableOccupancy> findHistory(@Param("tableId") Long tableId);

	@Query("""
			select o from TableOccupancy o
			where o.table.id in :tableIds
				and o.releasedAt is null
			""")
	List<TableOccupancy> findActiveByTableIds(@Param("tableIds") List<Long> tableIds);

	@Modifying
	@Query("""
			update TableOccupancy o
			set o.releasedAt = :releasedAt
			where o.reservationId = :reservationId
				and o.releasedAt is null
			""")
	int releaseActiveByReservationId(@Param("reservationId") Long reservationId,
			@Param("releasedAt") LocalDateTime releasedAt);
}

