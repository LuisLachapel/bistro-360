package com.luis_jsx.bistro_360.auth.application;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import com.luis_jsx.bistro_360.audit.application.AuditRecorder;
import com.luis_jsx.bistro_360.auth.domain.RefreshTokenRepository;
import com.luis_jsx.bistro_360.auth.domain.Role;
import com.luis_jsx.bistro_360.auth.domain.RoleRepository;
import com.luis_jsx.bistro_360.auth.domain.User;
import com.luis_jsx.bistro_360.auth.domain.UserRepository;
import com.luis_jsx.bistro_360.auth.dto.UserCreateRequest;
import com.luis_jsx.bistro_360.auth.dto.UserResponse;
import com.luis_jsx.bistro_360.auth.dto.UserRolesUpdateRequest;
import com.luis_jsx.bistro_360.auth.dto.UserUpdateRequest;
import com.luis_jsx.bistro_360.common.dto.PageResponse;
import com.luis_jsx.bistro_360.common.error.InvalidSortException;

@Service
public class UserService {

	private static final Set<String> ALLOWED_SORT_FIELDS = Set.of("id", "email", "fullName", "enabled");
	private static final String ADMIN = "ADMIN";

	private final UserRepository userRepository;
	private final RoleRepository roleRepository;
	private final RefreshTokenRepository refreshTokenRepository;
	private final PasswordEncoder passwordEncoder;
	private final UserMapper userMapper;
	private final AuditRecorder auditRecorder;
	private final Clock clock;

	public UserService(UserRepository userRepository, RoleRepository roleRepository,
			RefreshTokenRepository refreshTokenRepository, PasswordEncoder passwordEncoder, UserMapper userMapper,
			AuditRecorder auditRecorder, Clock clock) {
		this.userRepository = userRepository;
		this.roleRepository = roleRepository;
		this.refreshTokenRepository = refreshTokenRepository;
		this.passwordEncoder = passwordEncoder;
		this.userMapper = userMapper;
		this.auditRecorder = auditRecorder;
		this.clock = clock;
	}

	@Transactional(readOnly = true)
	public PageResponse<UserResponse> list(Pageable pageable, String q, Boolean enabled, String role) {
		validateSort(pageable.getSort());
		Pageable effectivePageable = withIdTieBreaker(pageable);
		String normalizedRole = normalizeRoleFilter(role);
		Page<User> page = userRepository.search(likePattern(q), enabled, normalizedRole, effectivePageable);
		return PageResponse.from(page.map(userMapper::toResponse));
	}

	@Transactional(readOnly = true)
	public UserResponse get(Long id) {
		return userMapper.toResponse(findWithRoles(id));
	}

	@Transactional(isolation = Isolation.READ_COMMITTED)
	public UserResponse create(UserCreateRequest request) {
		String email = normalizeEmail(request.email());
		String fullName = requireText(request.fullName(), "fullName");
		Set<Role> roles = resolveRoles(request.roles(), "roles");
		if (userRepository.existsByEmail(email)) {
			throw new UserEmailTakenException();
		}

		User user = User.create(email, passwordEncoder.encode(request.password()), fullName, roles,
				LocalDateTime.now(clock));
		try {
			User saved = userRepository.saveAndFlush(user);
			auditRecorder.record("USER_CREATE", "USER", String.valueOf(saved.getId()), saved.getVersion(),
					"roles=" + String.join(",", codes(saved.getRoles())));
			return userMapper.toResponse(saved);
		} catch (DataIntegrityViolationException ex) {
			throw new UserEmailTakenException();
		}
	}

	@Transactional(isolation = Isolation.READ_COMMITTED)
	public UserResponse update(Long id, UserUpdateRequest request) {
		User user = findWithRoles(id);
		validateVersion(user, request.version());
		boolean changed = false;

		if (request.fullName() != null) {
			String fullName = requireText(request.fullName(), "fullName");
			if (!fullName.equals(user.getFullName())) {
				user.updateFullName(fullName, LocalDateTime.now(clock));
				changed = true;
			}
		}

		if (request.enabled() != null && request.enabled() != user.isEnabled()) {
			if (!request.enabled()) {
				ensureNotLastActiveAdmin(user);
				refreshTokenRepository.revokeAllByUserId(user.getId(), LocalDateTime.now(clock));
			}
			user.changeEnabled(request.enabled(), LocalDateTime.now(clock));
			changed = true;
		}

		if (request.password() != null) {
			user.changePassword(passwordEncoder.encode(request.password()), LocalDateTime.now(clock));
			refreshTokenRepository.revokeAllByUserId(user.getId(), LocalDateTime.now(clock));
			changed = true;
		}

		if (!changed) {
			return userMapper.toResponse(user);
		}
		try {
			User saved = userRepository.saveAndFlush(user);
			auditRecorder.record(updateAction(request), "USER", String.valueOf(saved.getId()), saved.getVersion(),
					null);
			return userMapper.toResponse(saved);
		} catch (OptimisticLockingFailureException ex) {
			throw new UserVersionConflictException();
		} catch (DataIntegrityViolationException ex) {
			throw new UserConflictException();
		}
	}

	private static String updateAction(UserUpdateRequest request) {
		boolean onlyEnabled = request.enabled() != null && request.fullName() == null && request.password() == null;
		if (onlyEnabled) {
			// DELETE /admin/users/{id}: deshabilitación lógica del usuario.
			return request.enabled() ? "USER_ENABLE" : "USER_DISABLE";
		}
		return "USER_UPDATE";
	}

	@Transactional(isolation = Isolation.READ_COMMITTED)
	public UserResponse replaceRoles(Long id, UserRolesUpdateRequest request) {
		User user = findWithRoles(id);
		validateVersion(user, request.version());
		Set<Role> roles = resolveRoles(request.roles(), "roles");
		Set<String> currentCodes = codes(user.getRoles());
		Set<String> newCodes = codes(roles);
		if (currentCodes.equals(newCodes)) {
			return userMapper.toResponse(user);
		}

		if (user.isEnabled() && user.hasRole(ADMIN) && !newCodes.contains(ADMIN)) {
			ensureNotLastActiveAdmin(user);
		}
		user.replaceRoles(roles, LocalDateTime.now(clock));
		try {
			User saved = userRepository.saveAndFlush(user);
			auditRecorder.record("USER_ROLES_SET", "USER", String.valueOf(saved.getId()), saved.getVersion(),
					"roles=" + String.join(",", codes(roles)));
			return userMapper.toResponse(saved);
		} catch (OptimisticLockingFailureException ex) {
			throw new UserVersionConflictException();
		} catch (DataIntegrityViolationException ex) {
			throw new UserConflictException();
		}
	}

	private void ensureNotLastActiveAdmin(User user) {
		if (!user.isEnabled() || !user.hasRole(ADMIN)) {
			return;
		}
		List<Long> adminIds = userRepository.findActiveAdminIds();
		if (adminIds.size() <= 1) {
			throw new LastAdminProtectedException();
		}
		userRepository.lockByIds(adminIds);
		if (userRepository.countActiveAdmins() <= 1) {
			throw new LastAdminProtectedException();
		}
	}

	private User findWithRoles(Long id) {
		return userRepository.findWithRolesById(id).orElseThrow(UserNotFoundException::new);
	}

	private Set<Role> resolveRoles(List<String> roles, String field) {
		if (roles == null || roles.isEmpty()) {
			throw new InvalidRoleException(field);
		}
		List<String> normalized = roles.stream()
				.map(role -> role == null ? "" : role.trim().toUpperCase(Locale.ROOT))
				.toList();
		if (normalized.stream().anyMatch(String::isBlank)
				|| normalized.stream().distinct().count() != normalized.size()) {
			throw new InvalidRoleException(field);
		}
		List<Role> found = roleRepository.findByCodeIn(normalized);
		if (found.size() != normalized.size()) {
			throw new InvalidRoleException(field);
		}
		return new LinkedHashSet<>(found);
	}

	private static Set<String> codes(Set<Role> roles) {
		Set<String> codes = new LinkedHashSet<>();
		roles.forEach(role -> codes.add(role.getCode()));
		return codes;
	}

	private String normalizeRoleFilter(String role) {
		if (!StringUtils.hasText(role)) {
			return null;
		}
		String normalized = role.trim().toUpperCase(Locale.ROOT);
		if (roleRepository.findByCode(normalized).isEmpty()) {
			throw new InvalidRoleException("role");
		}
		return normalized;
	}

	private static String normalizeEmail(String email) {
		return email == null ? null : email.trim().toLowerCase(Locale.ROOT);
	}

	private static String requireText(String value, String field) {
		String normalized = value == null ? null : value.trim();
		if (!StringUtils.hasText(normalized)) {
			throw new InvalidRoleException(field);
		}
		return normalized;
	}

	private static String likePattern(String q) {
		if (!StringUtils.hasText(q)) {
			return null;
		}
		String escaped = q.trim()
				.replace("\\", "\\\\")
				.replace("%", "\\%")
				.replace("_", "\\_");
		return "%" + escaped.toLowerCase(Locale.ROOT) + "%";
	}

	private static void validateVersion(User user, Integer version) {
		if (version != null && !Objects.equals(version, user.getVersion())) {
			throw new UserVersionConflictException();
		}
	}

	private static void validateSort(Sort sort) {
		for (Sort.Order order : sort) {
			if (!ALLOWED_SORT_FIELDS.contains(order.getProperty())) {
				throw new InvalidSortException("Invalid sort field");
			}
		}
	}

	private static Pageable withIdTieBreaker(Pageable pageable) {
		Sort sort = pageable.getSort();
		if (sort.getOrderFor("id") == null) {
			sort = sort.and(Sort.by(Sort.Direction.ASC, "id"));
		}
		return PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), sort);
	}
}
