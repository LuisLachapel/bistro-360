package com.luis_jsx.bistro_360.reservation.domain;

import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CustomerRepository extends JpaRepository<Customer, Long> {

	Optional<Customer> findFirstByEmailIgnoreCaseOrderByIdDesc(String email);

	Optional<Customer> findFirstByPhoneOrderByIdDesc(String phone);

	@Query(value = """
			select c from Customer c
			where (:q is null or lower(c.fullName) like :q escape '\\'
				or lower(c.email) like :q escape '\\'
				or lower(c.phone) like :q escape '\\')
			""", countQuery = """
			select count(c) from Customer c
			where (:q is null or lower(c.fullName) like :q escape '\\'
				or lower(c.email) like :q escape '\\'
				or lower(c.phone) like :q escape '\\')
			""")
	Page<Customer> searchAdmin(@Param("q") String q, Pageable pageable);

	boolean existsById(Long id);
}
