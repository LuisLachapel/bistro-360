package com.luis_jsx.bistro_360.dining.domain;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;

public interface RestaurantTableRepository extends JpaRepository<RestaurantTable, Long> {

	static final String ACTIVE_AND_AVAILABLE = """
			t.active = true
			and t.status = com.luis_jsx.bistro_360.dining.domain.RestaurantTable.Status.AVAILABLE
			""";

	@Query("""
			select t from RestaurantTable t
			where t.id = :id and t.active = true
			""")
	Optional<RestaurantTable> findActiveById(@Param("id") Long id);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("""
			select t from RestaurantTable t
			where t.id = :id
			""")
	Optional<RestaurantTable> lockById(@Param("id") Long id);

	@Query(value = """
			select t from RestaurantTable t
			where """ + " " + ACTIVE_AND_AVAILABLE + """
				and t.capacity >= :minCapacity
			""")
	List<RestaurantTable> findActiveCapacityAtLeast(@Param("minCapacity") Integer minCapacity);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query(value = """
			select t from RestaurantTable t
			where t.id in :ids
				and """ + " " + ACTIVE_AND_AVAILABLE)
	List<RestaurantTable> lockActiveAvailableByIds(@Param("ids") List<Long> ids);

	@Query(value = """
			select t from RestaurantTable t
			where (:includeDisabled = true or t.active = true)
				and (:zone is null or lower(t.zone) = lower(:zone))
				and (:status is null or t.status = :status)
				and (:minCapacity is null or t.capacity >= :minCapacity)
				and (:maxCapacity is null or t.capacity <= :maxCapacity)
			""", countQuery = """
			select count(t) from RestaurantTable t
			where (:includeDisabled = true or t.active = true)
				and (:zone is null or lower(t.zone) = lower(:zone))
				and (:status is null or t.status = :status)
				and (:minCapacity is null or t.capacity >= :minCapacity)
				and (:maxCapacity is null or t.capacity <= :maxCapacity)
			""")
	Page<RestaurantTable> searchAdmin(@Param("zone") String zone,
			@Param("status") RestaurantTable.Status status,
			@Param("minCapacity") Integer minCapacity, @Param("maxCapacity") Integer maxCapacity,
			@Param("includeDisabled") Boolean includeDisabled, Pageable pageable);
}
