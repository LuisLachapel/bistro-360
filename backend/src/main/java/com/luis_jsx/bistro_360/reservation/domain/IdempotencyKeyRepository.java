package com.luis_jsx.bistro_360.reservation.domain;

import java.time.LocalDateTime;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface IdempotencyKeyRepository extends JpaRepository<IdempotencyKey, Long> {

	Optional<IdempotencyKey> findByScopeAndKeyValue(String scope, String keyValue);

	@Modifying
	@Query("delete from IdempotencyKey k where k.expiresAt < :now")
	int deleteExpired(@Param("now") LocalDateTime now);
}
