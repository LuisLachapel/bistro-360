package com.luis_jsx.bistro_360.auth.application;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.luis_jsx.bistro_360.auth.domain.RoleRepository;
import com.luis_jsx.bistro_360.auth.dto.RoleResponse;

@Service
public class RoleService {

	private final RoleRepository roleRepository;

	public RoleService(RoleRepository roleRepository) {
		this.roleRepository = roleRepository;
	}

	@Transactional(readOnly = true)
	public List<RoleResponse> list() {
		return roleRepository.findAllByOrderByIdAsc().stream()
				.map(role -> new RoleResponse(role.getId(), role.getCode(), role.getName()))
				.toList();
	}
}
