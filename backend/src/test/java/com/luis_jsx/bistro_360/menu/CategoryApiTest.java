package com.luis_jsx.bistro_360.menu;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItems;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import com.jayway.jsonpath.JsonPath;
import com.luis_jsx.bistro_360.AbstractIntegrationTest;
import com.luis_jsx.bistro_360.menu.application.CategoryService;
import com.luis_jsx.bistro_360.menu.domain.Category;
import com.luis_jsx.bistro_360.menu.domain.CategoryRepository;
import com.luis_jsx.bistro_360.menu.dto.CategoryCreateRequest;
import com.luis_jsx.bistro_360.menu.dto.CategoryResponse;

@SpringBootTest
@AutoConfigureMockMvc
class CategoryApiTest extends AbstractIntegrationTest {

	private static final MediaType JSON = MediaType.APPLICATION_JSON;

	@Autowired
	MockMvc mockMvc;

	@Autowired
	CategoryRepository categoryRepository;

	@Autowired
	CategoryService categoryService;

	@BeforeEach
	void cleanCategories() {
		categoryRepository.deleteAllInBatch();
	}

	@Test
	void publicListingReturnsOnlyActiveCategoriesInDisplayOrder() throws Exception {
		persist("Dinner", "dinner", null, (short) 2, true);
		persist("Lunch", "lunch", null, (short) 1, true);
		persist("Archived", "archived", null, (short) 0, false);

		mockMvc.perform(get("/api/v1/menu/categories"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$", hasSize(2)))
				.andExpect(jsonPath("$[0].name").value("Lunch"))
				.andExpect(jsonPath("$[1].name").value("Dinner"))
				.andExpect(jsonPath("$[0].active").value(true));
	}

	@Test
	void publicListingIsEmptyWhenNoActiveCategoriesExist() throws Exception {
		persist("Archived", "archived", null, (short) 0, false);

		mockMvc.perform(get("/api/v1/menu/categories"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$", hasSize(0)));
	}

	@Test
	void createCategoryAppliesDefaultsAndLocation() throws Exception {
		ResultActions result = adminPost("""
				{
				  "name": "  Food  ",
				  "slug": "food",
				  "description": "   "
				}
				""")
				.andExpect(status().isCreated())
				.andExpect(header().string("Location", containsString("/api/v1/admin/categories/")))
				.andExpect(jsonPath("$.name").value("Food"))
				.andExpect(jsonPath("$.slug").value("food"))
				.andExpect(jsonPath("$.description").value(nullValue()))
				.andExpect(jsonPath("$.displayOrder").value(0))
				.andExpect(jsonPath("$.active").value(true))
				.andExpect(jsonPath("$.version").value(0));

		Integer id = JsonPath.read(result.andReturn().getResponse().getContentAsString(), "$.id");
		mockMvc.perform(get("/api/v1/menu/categories"))
				.andExpect(jsonPath("$[0].id").value(id));
	}

	@Test
	void createCategoryValidationReturnsFieldErrors() throws Exception {
		adminPost("""
				{
				  "name": " ",
				  "slug": "Invalid Slug",
				  "description": "ok",
				  "displayOrder": -1
				}
				""")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
				.andExpect(jsonPath("$.errors").isArray())
				.andExpect(jsonPath("$.errors[*].field", org.hamcrest.Matchers.hasItems("name", "slug", "displayOrder")));
	}

	@Test
	void createCategoryRejectsMissingNameAndSlug() throws Exception {
		adminPost("{}")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
				.andExpect(jsonPath("$.errors[*].field", org.hamcrest.Matchers.hasItems("name", "slug")));
	}

	@Test
	void createCategoryRejectsDescriptionLongerThanMaximum() throws Exception {
		String description = "a".repeat(256);

		adminPost("""
				{"name":"Food","slug":"food","description":"%s"}
				""".formatted(description))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
				.andExpect(jsonPath("$.errors[*].field").value(hasItems("description")));
	}

	@Test
	void createCategoryAcceptsMaximumDisplayOrderAndRejectsAboveIt() throws Exception {
		adminPost("""
				{"name":"Food","slug":"food","displayOrder":32767}
				""")
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.displayOrder").value(32767));

		adminPost("""
				{"name":"Other","slug":"other","displayOrder":32768}
				""")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
	}

	@Test
	void createCategoryRejectsDuplicateNameAndSlug() throws Exception {
		persist("Café", "cafe", null, (short) 0, true);

		adminPost("""
				{"name":"Cafe","slug":"cafe-2"}
				""")
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code").value("CATEGORY_NAME_TAKEN"));

		adminPost("""
				{"name":"Other","slug":"CAFE"}
				""")
				.andExpect(status().isBadRequest());
	}

	@Test
	void createCategoryRejectsDuplicateSlugIgnoringCase() throws Exception {
		persist("Food", "food", null, (short) 0, true);

		adminPost("""
				{"name":"Other","slug":"FooD"}
				""")
				.andExpect(status().isBadRequest());
	}

	@Test
	void createCategoryRejectsDuplicateSlugWithDifferentName() throws Exception {
		persist("Food", "food", null, (short) 0, true);

		adminPost("""
				{"name":"Other","slug":"food"}
				""")
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code").value("CATEGORY_SLUG_TAKEN"));
	}

	@Test
	void adminListingIncludesInactiveAndFiltersByActive() throws Exception {
		persist("Active", "active", null, (short) 0, true);
		persist("Inactive", "inactive", null, (short) 1, false);

		mockMvc.perform(get("/api/v1/admin/categories")
						.with(user("admin").roles("ADMIN")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content", hasSize(2)))
				.andExpect(jsonPath("$.totalElements").value(2))
				.andExpect(jsonPath("$.page").value(0))
				.andExpect(jsonPath("$.size").value(10))
				.andExpect(jsonPath("$.totalPages").value(1));

		mockMvc.perform(get("/api/v1/admin/categories")
						.param("active", "false")
						.with(user("admin").roles("ADMIN")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content", hasSize(1)))
				.andExpect(jsonPath("$.content[0].name").value("Inactive"));
	}

	@Test
	void adminListingSupportsPaginationAndAllowedSort() throws Exception {
		persist("C", "c", null, (short) 3, true);
		persist("A", "a", null, (short) 2, true);
		persist("B", "b", null, (short) 1, true);

		mockMvc.perform(get("/api/v1/admin/categories")
						.param("page", "0")
						.param("size", "2")
						.param("sort", "name,asc")
						.with(user("admin").roles("ADMIN")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content", hasSize(2)))
				.andExpect(jsonPath("$.content[0].name").value("A"))
				.andExpect(jsonPath("$.content[1].name").value("B"))
				.andExpect(jsonPath("$.totalElements").value(3))
				.andExpect(jsonPath("$.totalPages").value(2));
	}

	@Test
	void adminListingUsesIdAsTieBreakerForEqualDisplayOrder() throws Exception {
		Category first = persist("Alpha", "alpha", null, (short) 1, true);
		Category second = persist("Beta", "beta", null, (short) 1, true);

		mockMvc.perform(get("/api/v1/admin/categories")
						.param("sort", "displayOrder,asc")
						.with(user("admin").roles("ADMIN")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content[0].id").value(first.getId().intValue()))
				.andExpect(jsonPath("$.content[1].id").value(second.getId().intValue()));
	}

	@Test
	void adminListingRejectsInvalidPageSizes() throws Exception {
		mockMvc.perform(get("/api/v1/admin/categories")
						.param("size", "0")
						.with(user("admin").roles("ADMIN")))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
				.andExpect(jsonPath("$.errors[0].field").value("size"));

		mockMvc.perform(get("/api/v1/admin/categories")
						.param("size", "101")
						.with(user("admin").roles("ADMIN")))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));

		mockMvc.perform(get("/api/v1/admin/categories")
						.param("size", "100")
						.with(user("admin").roles("ADMIN")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.size").value(100));
	}

	@Test
	void adminListingRejectsInvalidSortFieldAndDirection() throws Exception {
		mockMvc.perform(get("/api/v1/admin/categories")
						.param("sort", "description,asc")
						.with(user("admin").roles("ADMIN")))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("INVALID_SORT"));

		mockMvc.perform(get("/api/v1/admin/categories")
						.param("sort", "name,sideways")
						.with(user("admin").roles("ADMIN")))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("INVALID_SORT"));
	}

	@Test
	void patchUpdatesOnlyProvidedFieldsAndIncrementsVersion() throws Exception {
		Category category = persist("Food", "food", "Original", (short) 1, true);

		mockMvc.perform(patch("/api/v1/admin/categories/{id}", category.getId())
						.with(user("admin").roles("ADMIN"))
						.contentType(JSON)
						.content("""
								{"description":"Updated","displayOrder":5}
								"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.name").value("Food"))
				.andExpect(jsonPath("$.slug").value("food"))
				.andExpect(jsonPath("$.description").value("Updated"))
				.andExpect(jsonPath("$.displayOrder").value(5))
				.andExpect(jsonPath("$.version").value(1));
	}

	@Test
	void patchWithoutChangesKeepsVersion() throws Exception {
		Category category = persist("Food", "food", "Same", (short) 1, true);

		mockMvc.perform(patch("/api/v1/admin/categories/{id}", category.getId())
						.with(user("admin").roles("ADMIN"))
						.contentType(JSON)
						.content("""
								{"name":"Food","slug":"food","description":"Same","displayOrder":1}
								"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.version").value(0));
	}

	@Test
	void patchCanClearDescription() throws Exception {
		Category category = persist("Food", "food", "Original", (short) 1, true);

		mockMvc.perform(patch("/api/v1/admin/categories/{id}", category.getId())
						.with(user("admin").roles("ADMIN"))
						.contentType(JSON)
						.content("""
								{"description":"   "}
								"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.description").value(nullValue()))
				.andExpect(jsonPath("$.version").value(1));
	}

	@Test
	void patchRejectsStaleVersion() throws Exception {
		Category category = persist("Food", "food", null, (short) 0, true);

		mockMvc.perform(patch("/api/v1/admin/categories/{id}", category.getId())
						.with(user("admin").roles("ADMIN"))
						.contentType(JSON)
						.content("""
								{"name":"Changed","version":99}
								"""))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code").value("CATEGORY_VERSION_CONFLICT"));
	}

	@Test
	void patchRejectsDuplicateNameAndMissingCategory() throws Exception {
		Category category = persist("Food", "food", null, (short) 0, true);
		persist("Drink", "drink", null, (short) 1, true);

		mockMvc.perform(patch("/api/v1/admin/categories/{id}", category.getId())
						.with(user("admin").roles("ADMIN"))
						.contentType(JSON)
						.content("""
								{"name":"Drink"}
								"""))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code").value("CATEGORY_NAME_TAKEN"));

		mockMvc.perform(patch("/api/v1/admin/categories/{id}", 999999)
						.with(user("admin").roles("MANAGER"))
						.contentType(JSON)
						.content("""
								{"name":"Anything"}
								"""))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.code").value("CATEGORY_NOT_FOUND"));
	}

	@Test
	void deleteIsIdempotentAndAllowsNameReuse() throws Exception {
		Category category = persist("Food", "food", null, (short) 0, true);

		mockMvc.perform(delete("/api/v1/admin/categories/{id}", category.getId())
						.with(user("admin").roles("ADMIN")))
				.andExpect(status().isNoContent());

		mockMvc.perform(delete("/api/v1/admin/categories/{id}", category.getId())
						.with(user("admin").roles("ADMIN")))
				.andExpect(status().isNoContent());

		mockMvc.perform(get("/api/v1/menu/categories"))
				.andExpect(jsonPath("$", hasSize(0)));

		adminPost("""
				{"name":"Food","slug":"food"}
				""")
				.andExpect(status().isCreated());
	}

	@Test
	void securityProtectsAdminRoutesAndLeavesPublicRouteOpen() throws Exception {
		mockMvc.perform(get("/api/v1/menu/categories"))
				.andExpect(status().isOk());

		mockMvc.perform(get("/api/v1/admin/categories"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("UNAUTHORIZED"));

		mockMvc.perform(get("/api/v1/admin/categories")
						.with(user("waiter").roles("WAITER")))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.code").value("FORBIDDEN"));
	}

	@Test
	void adminAndManagerCanAccessAdminRoutes() throws Exception {
		mockMvc.perform(get("/api/v1/admin/categories")
						.with(user("admin").roles("ADMIN")))
				.andExpect(status().isOk());

		mockMvc.perform(get("/api/v1/admin/categories")
						.with(user("manager").roles("MANAGER")))
				.andExpect(status().isOk());
	}

	@Test
	void methodAndMediaTypeErrorsUseProblemDetails() throws Exception {
		mockMvc.perform(post("/api/v1/menu/categories"))
				.andExpect(status().isMethodNotAllowed())
				.andExpect(jsonPath("$.code").value("METHOD_NOT_ALLOWED"));

		mockMvc.perform(post("/api/v1/admin/categories")
						.with(user("admin").roles("ADMIN"))
						.contentType(MediaType.TEXT_PLAIN)
						.content("{}"))
				.andExpect(status().isUnsupportedMediaType())
				.andExpect(jsonPath("$.code").value("UNSUPPORTED_MEDIA_TYPE"));
	}

	@Test
	void malformedJsonAndInvalidPathVariableUseValidationProblem() throws Exception {
		adminPost("{")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));

		mockMvc.perform(patch("/api/v1/admin/categories/not-a-number")
						.with(user("admin").roles("ADMIN"))
						.contentType(JSON)
						.content("{}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
				.andExpect(jsonPath("$.errors[0].field").value("id"));
	}

	@Test
	void unknownRouteReturnsNotFoundProblem() throws Exception {
		mockMvc.perform(get("/api/v1/unknown")
						.with(user("admin").roles("ADMIN")))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.code").value("NOT_FOUND"));
	}

	@Test
	void unexpectedErrorIsSanitized() throws Exception {
		mockMvc.perform(get("/api/v1/test/failure")
						.with(user("admin").roles("ADMIN")))
				.andExpect(status().isInternalServerError())
				.andExpect(jsonPath("$.code").value("INTERNAL_ERROR"))
				.andExpect(jsonPath("$.detail").value("Unexpected error"));
	}

	@TestConfiguration
	static class FailingControllerConfig {

		@Bean
		FailingController failingController() {
			return new FailingController();
		}
	}

	@RestController
	static class FailingController {

		@GetMapping("/api/v1/test/failure")
		void failure() {
			throw new IllegalStateException("sensitive detail");
		}
	}

	@Test
	void concurrentCreateAllowsOnlyOneWinner() throws Exception {
		CategoryCreateRequest request = new CategoryCreateRequest("Food", "food", null, null);
		CountDownLatch start = new CountDownLatch(1);
		ExecutorService executor = Executors.newFixedThreadPool(2);
		try {
			Future<Object> first = executor.submit(() -> createAfterLatch(request, start));
			Future<Object> second = executor.submit(() -> createAfterLatch(request, start));
			start.countDown();

			List<Object> results = List.of(
					first.get(15, TimeUnit.SECONDS),
					second.get(15, TimeUnit.SECONDS));

			assertThat(results.stream().filter(CategoryResponse.class::isInstance)).hasSize(1);
			assertThat(results.stream().filter(RuntimeException.class::isInstance)).hasSize(1);
			assertThat(categoryRepository.count()).isEqualTo(1);
		} finally {
			executor.shutdownNow();
		}
	}

	@Test
	void concurrentHttpCreateReturnsCreatedAndConflict() throws Exception {
		CountDownLatch start = new CountDownLatch(1);
		ExecutorService executor = Executors.newFixedThreadPool(2);
		try {
			Future<Integer> first = executor.submit(() -> createStatusAfterLatch(start));
			Future<Integer> second = executor.submit(() -> createStatusAfterLatch(start));
			start.countDown();

			assertThat(List.of(first.get(15, TimeUnit.SECONDS), second.get(15, TimeUnit.SECONDS)))
					.containsExactlyInAnyOrder(201, 409);
			assertThat(categoryRepository.count()).isEqualTo(1);
		} finally {
			executor.shutdownNow();
		}
	}

	@Test
	void staleEntityVersionIsRejectedByDatabase() {
		Category category = persist("Food", "food", null, (short) 0, true);
		Category stale = categoryRepository.findById(category.getId()).orElseThrow();
		Category current = categoryRepository.findById(category.getId()).orElseThrow();

		current.rename("Current");
		categoryRepository.saveAndFlush(current);

		stale.rename("Stale");
		assertThatThrownBy(() -> categoryRepository.saveAndFlush(stale))
				.isInstanceOf(OptimisticLockingFailureException.class);
	}

	private int createStatusAfterLatch(CountDownLatch start) throws Exception {
		start.await();
		return mockMvc.perform(post("/api/v1/admin/categories")
						.with(user("admin").roles("ADMIN"))
						.contentType(JSON)
						.content("""
								{"name":"Concurrent","slug":"concurrent"}
								"""))
				.andReturn()
				.getResponse()
				.getStatus();
	}

	private Object createAfterLatch(CategoryCreateRequest request, CountDownLatch start) throws InterruptedException {
		start.await();
		try {
			return categoryService.create(request);
		} catch (RuntimeException ex) {
			return ex;
		}
	}

	private ResultActions adminPost(String body) throws Exception {
		return mockMvc.perform(post("/api/v1/admin/categories")
				.with(user("admin").roles("ADMIN"))
				.contentType(JSON)
				.content(body));
	}

	private Category persist(String name, String slug, String description, short displayOrder, boolean active) {
		Category category = Category.create(name, slug, description, displayOrder);
		if (!active) {
			category.deactivate();
		}
		return categoryRepository.saveAndFlush(category);
	}
}
