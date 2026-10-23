package com.luis_jsx.bistro_360.auth.domain;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;

public interface UserRepository extends JpaRepository<User, Long> {

	Optional<User> findByEmail(String email);

	boolean existsByEmail(String email);

	@EntityGraph(attributePaths = "roles")
	@Query("select u from User u where u.id = :id")
	Optional<User> findWithRolesById(@Param("id") Long id);

	@EntityGraph(attributePaths = "roles")
	@Query("select u from User u where u.email = :email")
	Optional<User> findWithRolesByEmail(@Param("email") String email);

	@Query("""
			select u from User u
			where (:q is null
				or lower(u.email) like :q escape '\\'
				or lower(u.fullName) like :q escape '\\')
			and (:enabled is null or u.enabled = :enabled)
			and (:role is null or exists (
				select 1 from u.roles r where r.code = :role))
			""")
	Page<User> search(@Param("q") String q, @Param("enabled") Boolean enabled, @Param("role") String role,
			Pageable pageable);

	@Query("""
			select u.id from User u join u.roles r
			where r.code = 'ADMIN' and u.enabled = true
			order by u.id asc
			""")
	List<Long> findActiveAdminIds();

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select u from User u where u.id in :ids order by u.id asc")
	List<User> lockByIds(@Param("ids") Collection<Long> ids);

	@Query("""
			select count(u) from User u join u.roles r
			where r.code = 'ADMIN' and u.enabled = true
			""")
	long countActiveAdmins();

	@Query("select count(u) > 0 from User u join u.roles r where r.code = 'ADMIN' and u.enabled = true")
	boolean existsActiveAdmin();

	@Modifying(flushAutomatically = true)
	@Query("update User u set u.lastLoginAt = :now where u.id = :id")
	int updateLastLoginAt(@Param("id") Long id, @Param("now") LocalDateTime now);
}
