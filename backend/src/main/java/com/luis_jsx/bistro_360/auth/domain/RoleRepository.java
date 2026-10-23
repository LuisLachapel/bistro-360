package com.luis_jsx.bistro_360.auth.domain;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface RoleRepository extends JpaRepository<Role, Short> {

	Optional<Role> findByCode(String code);

	List<Role> findAllByOrderByIdAsc();

	List<Role> findByCodeIn(Collection<String> codes);
}
