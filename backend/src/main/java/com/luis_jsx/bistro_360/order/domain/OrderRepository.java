package com.luis_jsx.bistro_360.order.domain;

import java.time.LocalDate;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OrderRepository extends JpaRepository<Order, Long> {

	@Query(value = """
			select o from Order o
			where (:status is null or o.status = :status)
				and (:businessDate is null or o.businessDate = :businessDate)
				and (:tableId is null or o.table.id = :tableId)
				and (:channel is null or o.channel = :channel)
			""", countQuery = """
			select count(o) from Order o
			where (:status is null or o.status = :status)
				and (:businessDate is null or o.businessDate = :businessDate)
				and (:tableId is null or o.table.id = :tableId)
				and (:channel is null or o.channel = :channel)
			""")
	Page<Order> searchAdmin(@Param("status") Order.Status status, @Param("businessDate") LocalDate businessDate,
			@Param("tableId") Long tableId, @Param("channel") Order.Channel channel, Pageable pageable);

	@Query("""
			select o from Order o
			where o.table.id = :tableId
				and o.status = com.luis_jsx.bistro_360.order.domain.Order.Status.OPEN
				and o.channel = com.luis_jsx.bistro_360.order.domain.Order.Channel.DINE_IN
			""")
	Optional<Order> findOpenDineInByTableId(@Param("tableId") Long tableId);
}
