package com.luis_jsx.bistro_360.order.domain;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OrderItemRepository extends JpaRepository<OrderItem, Long> {

	@Query("select i from OrderItem i where i.order.id = :orderId")
	List<OrderItem> findByOrderId(@Param("orderId") Long orderId);

	@Query("select i from OrderItem i where i.id = :id and i.order.id = :orderId")
	Optional<OrderItem> findByIdAndOrderId(@Param("id") Long id, @Param("orderId") Long orderId);

	@Query("""
			select coalesce(sum(i.lineTotal), 0)
			from OrderItem i
			where i.order.id = :orderId
			""")
	BigDecimal sumLineTotalByOrderId(@Param("orderId") Long orderId);
}
