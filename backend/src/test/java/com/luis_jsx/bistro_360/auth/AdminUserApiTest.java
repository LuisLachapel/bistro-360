package com.luis_jsx.bistro_360.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.MvcResult;

import com.jayway.jsonpath.JsonPath;
import com.luis_jsx.bistro_360.auth.application.LastAdminProtectedException;
import com.luis_jsx.bistro_360.auth.application.UserService;
import com.luis_jsx.bistro_360.auth.dto.UserResponse;
import com.luis_jsx.bistro_360.auth.dto.UserUpdateRequest;

class AdminUserApiTest extends AbstractAuthApiTest {

	@Autowired
	private UserService userService;

	@Test
	void listsFiltersSortsAndRejectsInvalidRoleAndSort() throws Exception {
		createUser("host@bistro360.local", "Host12345", "100% Host", "HOST");
		createUser("waiter@bistro360.local", "Waiter12345", "Waiter", "WAITER");

		mockMvc.perform(get("/api/v1/admin/users")
						.with(user("admin").roles("ADMIN")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content", hasSize(3)))
				.andExpect(jsonPath("$.page").value(0))
				.andExpect(jsonPath("$.size").value(20))
				.andExpect(jsonPath("$.totalElements").value(3));

		mockMvc.perform(get("/api/v1/admin/users")
						.param("q", "100%")
						.with(user("admin").roles("ADMIN")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content", hasSize(1)))
				.andExpect(jsonPath("$.content[0].email").value("host@bistro360.local"));

		mockMvc.perform(get("/api/v1/admin/users")
						.param("role", "HOST")
						.param("enabled", "true")
						.with(user("admin").roles("ADMIN")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content", hasSize(1)));

		mockMvc.perform(get("/api/v1/admin/users")
						.param("role", "SUPERVISOR")
						.with(user("admin").roles("ADMIN")))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
				.andExpect(jsonPath("$.errors[0].field").value("role"));

		mockMvc.perform(get("/api/v1/admin/users")
						.param("sort", "passwordHash,asc")
						.with(user("admin").roles("ADMIN")))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("INVALID_SORT"));
	}

	@Test
	void createsUserWithLocationAndNoSecrets() throws Exception {
		MvcResult result = mockMvc.perform(post("/api/v1/admin/users")
						.with(user("admin").roles("ADMIN"))
						.contentType(JSON)
						.content("""
								{"email":"  Host@Bistro360.Local ","fullName":" Host ","password":"Host12345","roles":["HOST"]}
								"""))
				.andExpect(status().isCreated())
				.andExpect(header().string("Location", containsString("/api/v1/admin/users/")))
				.andExpect(jsonPath("$.email").value("host@bistro360.local"))
				.andExpect(jsonPath("$.fullName").value("Host"))
				.andExpect(jsonPath("$.enabled").value(true))
				.andExpect(jsonPath("$.roles", hasItem("HOST")))
				.andExpect(jsonPath("$.lastLoginAt").value(nullValue()))
				.andExpect(jsonPath("$.version").value(0))
				.andExpect(jsonPath("$.password").doesNotExist())
				.andExpect(jsonPath("$.passwordHash").doesNotExist())
				.andReturn();

		Integer id = JsonPath.read(result.getResponse().getContentAsString(), "$.id");
		mockMvc.perform(get("/api/v1/admin/users/{id}", id)
						.with(user("admin").roles("ADMIN")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.email").value("host@bistro360.local"));
	}

	@Test
	void rejectsDuplicateEmailAndInvalidRoles() throws Exception {
		mockMvc.perform(post("/api/v1/admin/users")
						.with(user("admin").roles("ADMIN"))
						.contentType(JSON)
						.content("""
								{"email":"ADMIN@bistro360.local","fullName":"Duplicate","password":"Host12345","roles":["HOST"]}
								"""))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code").value("USER_EMAIL_TAKEN"));

		mockMvc.perform(post("/api/v1/admin/users")
						.with(user("admin").roles("ADMIN"))
						.contentType(JSON)
						.content("""
								{"email":"other@bistro360.local","fullName":"Other","password":"Host12345","roles":["SUPERVISOR"]}
								"""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
				.andExpect(jsonPath("$.errors[0].field").value("roles"));

		mockMvc.perform(post("/api/v1/admin/users")
						.with(user("admin").roles("ADMIN"))
						.contentType(JSON)
						.content("""
								{"email":"other@bistro360.local","fullName":"Other","password":"short","roles":[]}
								"""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
	}

	@Test
	void updatesUserAndEnforcesOptimisticVersion() throws Exception {
		var host = createUser("host@bistro360.local", "Host12345", "Host", "HOST");

		mockMvc.perform(patch("/api/v1/admin/users/{id}", host.getId())
						.with(user("admin").roles("ADMIN"))
						.contentType(JSON)
						.content("""
								{"fullName":"Updated Host","version":0}
								"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.fullName").value("Updated Host"))
				.andExpect(jsonPath("$.version").value(1));

		mockMvc.perform(patch("/api/v1/admin/users/{id}", host.getId())
						.with(user("admin").roles("ADMIN"))
						.contentType(JSON)
						.content("""
								{"fullName":"Updated Host","version":1}
								"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.version").value(1));

		mockMvc.perform(patch("/api/v1/admin/users/{id}", host.getId())
						.with(user("admin").roles("ADMIN"))
						.contentType(JSON)
						.content("""
								{"fullName":"Stale","version":0}
								"""))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code").value("USER_VERSION_CONFLICT"));

		mockMvc.perform(patch("/api/v1/admin/users/{id}", 999999)
						.with(user("admin").roles("ADMIN"))
						.contentType(JSON)
						.content("""
								{"fullName":"Missing"}
								"""))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.code").value("USER_NOT_FOUND"));
	}

	@Test
	void protectsLastActiveAdminFromDisableAndRoleRemoval() throws Exception {
		mockMvc.perform(patch("/api/v1/admin/users/{id}", admin.getId())
						.with(user("admin").roles("ADMIN"))
						.contentType(JSON)
						.content("""
								{"enabled":false}
								"""))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code").value("LAST_ADMIN_PROTECTED"));

		mockMvc.perform(put("/api/v1/admin/users/{id}/roles", admin.getId())
						.with(user("admin").roles("ADMIN"))
						.contentType(JSON)
						.content("""
								{"roles":["MANAGER"],"version":0}
								"""))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code").value("LAST_ADMIN_PROTECTED"));
	}

	@Test
	void replacingRolesIsIdempotentWhenCodesAreIdentical() throws Exception {
		var host = createUser("host@bistro360.local", "Host12345", "Host", "HOST");

		mockMvc.perform(put("/api/v1/admin/users/{id}/roles", host.getId())
						.with(user("admin").roles("ADMIN"))
						.contentType(JSON)
						.content("""
								{"roles":["HOST"],"version":0}
								"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.version").value(0))
				.andExpect(jsonPath("$.roles", hasItem("HOST")));
	}

	@Test
	void deactivatesUserAndRejectsManager() throws Exception {
		var host = createUser("host@bistro360.local", "Host12345", "Host", "HOST");

		mockMvc.perform(delete("/api/v1/admin/users/{id}", host.getId())
						.with(user("admin").roles("ADMIN")))
				.andExpect(status().isNoContent());

		mockMvc.perform(get("/api/v1/admin/users/{id}", host.getId())
						.with(user("admin").roles("ADMIN")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.enabled").value(false));

		mockMvc.perform(get("/api/v1/admin/users")
						.with(user("manager").roles("MANAGER")))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.code").value("FORBIDDEN"));
	}

	@Test
	void onlyOneConcurrentAdminDisableSucceeds() throws Exception {
		var otherAdmin = createUser("other-admin@bistro360.local", "Admin12345", "Other Admin", "ADMIN");
		ExecutorService executor = Executors.newFixedThreadPool(2);
		CountDownLatch ready = new CountDownLatch(2);
		CountDownLatch start = new CountDownLatch(1);
		try {
			Future<Object> first = executor.submit(disableAtStart(admin, ready, start));
			Future<Object> second = executor.submit(disableAtStart(otherAdmin, ready, start));
			ready.await(5, TimeUnit.SECONDS);
			start.countDown();

			Object firstResult = first.get(30, TimeUnit.SECONDS);
			Object secondResult = second.get(30, TimeUnit.SECONDS);

			long successes = countInstances(firstResult, secondResult, UserResponse.class);
			long protectedFailures = countInstances(firstResult, secondResult, LastAdminProtectedException.class);
			assertThat(successes).isEqualTo(1);
			assertThat(protectedFailures).isEqualTo(1);
			assertThat(jdbcTemplate.queryForObject("""
					SELECT COUNT(*)
					FROM users u
					JOIN user_roles ur ON ur.user_id = u.id
					JOIN roles r ON r.id = ur.role_id
					WHERE r.code = 'ADMIN' AND u.enabled = true
					""", Long.class)).isEqualTo(1);
		} finally {
			executor.shutdownNow();
			executor.awaitTermination(5, TimeUnit.SECONDS);
		}
	}

	private Callable<Object> disableAtStart(com.luis_jsx.bistro_360.auth.domain.User target, CountDownLatch ready,
			CountDownLatch start) {
		return () -> {
			ready.countDown();
			start.await(5, TimeUnit.SECONDS);
			try {
				return userService.update(target.getId(), new UserUpdateRequest(null, false, null, null));
			} catch (Exception ex) {
				return ex;
			}
		};
	}

	private static long countInstances(Object first, Object second, Class<?> type) {
		long count = 0;
		if (type.isInstance(first)) {
			count++;
		}
		if (type.isInstance(second)) {
			count++;
		}
		return count;
	}
}
