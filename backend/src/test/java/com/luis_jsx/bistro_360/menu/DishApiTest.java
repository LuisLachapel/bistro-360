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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import com.jayway.jsonpath.JsonPath;
import com.luis_jsx.bistro_360.AbstractIntegrationTest;
import com.luis_jsx.bistro_360.menu.domain.Category;
import com.luis_jsx.bistro_360.menu.domain.CategoryRepository;
import com.luis_jsx.bistro_360.menu.domain.Dish;
import com.luis_jsx.bistro_360.menu.domain.DishRepository;

@SpringBootTest
@AutoConfigureMockMvc
class DishApiTest extends AbstractIntegrationTest {

	private static final MediaType JSON = MediaType.APPLICATION_JSON;
	private static final LocalDateTime DEFAULT_TIME = LocalDateTime.parse("2026-10-25T10:00:00");

	@Autowired
	MockMvc mockMvc;

	@Autowired
	DishRepository dishRepository;

	@Autowired
	CategoryRepository categoryRepository;

	@BeforeEach
	void cleanDishes() {
		dishRepository.deleteAllInBatch();
		categoryRepository.deleteAllInBatch();
	}

	private Category saveCategory(String name, String slug, boolean active) {
		Category category = Category.create(name, slug, null, (short) 1);
		if (!active) {
			category.deactivate();
		}
		return categoryRepository.saveAndFlush(category);
	}

	private Dish saveDish(Category category, String name, BigDecimal price, boolean available) {
		Dish dish = Dish.create(category, name, "Food", price, null, available, DEFAULT_TIME);
		return dishRepository.saveAndFlush(dish);
	}

	private Dish saveDish(Category category, String name, BigDecimal price, boolean available, boolean deleted) {
		Dish dish = Dish.create(category, name, "Food", price, null, available, DEFAULT_TIME);
		if (deleted) {
			dish.markDeleted(DEFAULT_TIME);
		}
		return dishRepository.saveAndFlush(dish);
	}

	// Public tests

	@Test
	void publicCatalogShowsOnlyVisibleDishes() throws Exception {
		Category active = saveCategory("Food", "food", true);
		Category inactive = saveCategory("Prefabricated", "inactive", false);

		Dish food = saveDish(active, "Burger", new BigDecimal("9.50"), true);
		Dish hidden = saveDish(active, "Unavailable", new BigDecimal("5.50"), false);
		Dish deleted = saveDish(active, "Delete", new BigDecimal("6.50"), true, true);
		Dish inactiveCategory = saveDish(inactive, "Biscuit", new BigDecimal("4.50"), true);

		mockMvc.perform(get("/api/v1/menu/dishes"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content", hasSize(1)))
				.andExpect(jsonPath("$.content[0].name").value("Burger"))
				.andExpect(jsonPath("$.content[0].price").value("9.50"))
				.andExpect(jsonPath("$.content[0].available").value(true))
				.andExpect(jsonPath("$.content[0].deletedAt").value(nullValue()))
				.andExpect(jsonPath("$.totalElements").value(1))
				.andExpect(jsonPath("$.page").value(0))
				.andExpect(jsonPath("$.size").value(10))
				.andExpect(jsonPath("$.totalPages").value(1));
	}

	@Test
	void publicCatalogFiltersByCategoryAndSearchTerm() throws Exception {
		Category active = saveCategory("Food", "food", true);
		saveDish(active, "Chicken Soup", new BigDecimal("5.50"), true);
		saveDish(active, "Chicken Wings", new BigDecimal("9.50"), true);

		mockMvc.perform(get("/api/v1/menu/dishes")
						.param("categoryId", active.getId().toString())
						.param("q", "wings"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content", hasSize(1)))
				.andExpect(jsonPath("$.content[0].name").value("Chicken Wings"));
	}

	@Test
	void publicCatalogSearchMatchesWildcardsLiterally() throws Exception {
		Category active = saveCategory("Food", "food", true);
		saveDish(active, "100% chicken", new BigDecimal("6.50"), true);
		saveDish(active, "100% chicken with sauce", new BigDecimal("6.50"), true);

		mockMvc.perform(get("/api/v1/menu/dishes")
						.param("q", "%"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.totalElements").value(2));
	}

	@Test
	void publicCatalogPaginates() throws Exception {
		Category active = saveCategory("Food", "food", true);
		saveDish(active, "A", new BigDecimal("1.00"), true);
		saveDish(active, "B", new BigDecimal("2.00"), true);

		mockMvc.perform(get("/api/v1/menu/dishes")
						.param("page", "1")
						.param("size", "1"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content", hasSize(1)))
				.andExpect(jsonPath("$.content[0].name").value("B"))
				.andExpect(jsonPath("$.page").value(1))
				.andExpect(jsonPath("$.size").value(1))
				.andExpect(jsonPath("$.totalElements").value(2))
				.andExpect(jsonPath("$.totalPages").value(2));
	}

	@Test
	void publicDetailIsVisibleOrNotFound() throws Exception {
		Category active = saveCategory("Food", "food", true);
		Dish visible = saveDish(active, "Pancakes", new BigDecimal("8.00"), true);

		mockMvc.perform(get("/api/v1/menu/dishes/" + visible.getId()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.name").value("Pancakes"))
				.andExpect(jsonPath("$.price").value("8.00"));

		Dish unavailable = saveDish(active, "Unavailable", new BigDecimal("8.00"), false);
		Dish deleted = saveDish(active, "Deleted", new BigDecimal("8.00"), true, true);
		Category inactive = saveCategory("Inactive dishes", "inactive-dishes", false);
		Dish dishInInactiveCategory = saveDish(inactive, "Biscuit", new BigDecimal("8.00"), true);

		mockMvc.perform(get("/api/v1/menu/dishes/" + unavailable.getId()))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.code").value("DISH_NOT_FOUND"));
		mockMvc.perform(get("/api/v1/menu/dishes/" + deleted.getId()))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.code").value("DISH_NOT_FOUND"));
		mockMvc.perform(get("/api/v1/menu/dishes/" + dishInInactiveCategory.getId()))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.code").value("DISH_NOT_FOUND"));
	}

	// Admin CRUD tests

	@Test
	void adminCreatesDishWithDefaultsAndLocation() throws Exception {
		Category category = saveCategory("Food", "food", true);

		mockMvc.perform(post("/api/v1/admin/dishes")
						.with(user("admin").roles("ADMIN"))
						.contentType(JSON)
						.content("""
								{"categoryId":%d,"name":" Chicken ","description":"Chicken","price":"12.5"}
								""".formatted(category.getId())))
				.andExpect(status().isCreated())
				.andExpect(header().string("Location", containsString("/api/v1/admin/dishes/")))
				.andExpect(jsonPath("$.name").value("Chicken"))
				.andExpect(jsonPath("$.description").value("Chicken"))
				.andExpect(jsonPath("$.price").value("12.50"))
				.andExpect(jsonPath("$.available").value(true))
				.andExpect(jsonPath("$.version").value(0))
				.andExpect(jsonPath("$.deletedAt").value(nullValue()))
				.andExpect(jsonPath("$.createdAt").exists())
				.andExpect(jsonPath("$.updatedAt").exists());
	}

	@Test
	void adminCreateValidationReturnsFieldErrors() throws Exception {
		Category category = saveCategory("Food", "food", true);

		mockMvc.perform(post("/api/v1/admin/dishes")
						.with(user("admin").roles("ADMIN"))
						.contentType(JSON)
						.content("{\"name\":\"Food\",\"price\":\"1.00\",\"description\":\"x\"}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
				.andExpect(jsonPath("$.errors[*].field").value(hasItems("categoryId")));

		mockMvc.perform(post("/api/v1/admin/dishes")
						.with(user("admin").roles("ADMIN"))
						.contentType(JSON)
						.content("""
								{"categoryId":%d,"name":"","price":"1.00"}
								""".formatted(category.getId())))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));

		mockMvc.perform(post("/api/v1/admin/dishes")
						.with(user("admin").roles("ADMIN"))
						.contentType(JSON)
						.content("""
								{"categoryId":%d,"name":"Food"}
								""".formatted(category.getId())))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
	}

	@Test
	void adminCreateRejectsUnknownCategoryAndBadImageUrl() throws Exception {
		mockMvc.perform(post("/api/v1/admin/dishes")
						.with(user("admin").roles("ADMIN"))
						.contentType(JSON)
						.content("""
								{"categoryId":999999,"name":"Chicken","price":"1.00"}
								"""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
				.andExpect(jsonPath("$.errors[0].field").value("categoryId"));

		Category category = saveCategory("Food", "food", true);

		mockMvc.perform(post("/api/v1/admin/dishes")
						.with(user("admin").roles("ADMIN"))
						.contentType(JSON)
						.content("""
								{"categoryId":%d,"name":"Chicken","price":"1.00","imageUrl":"ftp://example"}
								""".formatted(category.getId())))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors[0].field").value("imageUrl"));

		String longDescription = "a".repeat(2001);
		mockMvc.perform(post("/api/v1/admin/dishes")
						.with(user("admin").roles("ADMIN"))
						.contentType(JSON)
						.content("""
								{"categoryId":%d,"name":"Chicken","price":"1.00","description":"%s"}
								""".formatted(category.getId(), longDescription)))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors[*].field").value(hasItems("description")));
	}

	@Test
	void adminCreatePriceBoundaryValidation() throws Exception {
		Category category = saveCategory("Food", "food", true);

		mockMvc.perform(post("/api/v1/admin/dishes")
						.with(user("admin").roles("ADMIN"))
						.contentType(JSON)
						.content("""
								{"categoryId":%d,"name":"Food","price":"99999999.99"}
								""".formatted(category.getId())))
				.andExpect(status().isCreated());

		mockMvc.perform(post("/api/v1/admin/dishes")
						.with(user("admin").roles("ADMIN"))
						.contentType(JSON)
						.content("""
								{"categoryId":%d,"name":"Food","price":"100000000.00"}
								""".formatted(category.getId())))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
	}

	@Test
	void adminUpdateReplacesEditableFieldsAndDoesNotTouchAvailability() throws Exception {
		Category original = saveCategory("Food", "food", true);
		Category other = saveCategory("Drink", "drink", true);
		Dish dish = saveDish(original, "Chicken", new BigDecimal("9.00"), true);

		mockMvc.perform(put("/api/v1/admin/dishes/{id}", dish.getId())
						.with(user("admin").roles("ADMIN"))
						.contentType(JSON)
						.content("""
								{"categoryId":%d,"name":"Pancakes","description":" ", "price":"10.00","imageUrl":"https://example"}
								""".formatted(other.getId())))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.name").value("Pancakes"))
				.andExpect(jsonPath("$.categoryId").value(other.getId().intValue()))
				.andExpect(jsonPath("$.price").value("10.00"))
				.andExpect(jsonPath("$.description").value(nullValue()))
				.andExpect(jsonPath("$.available").value(true))
				.andExpect(jsonPath("$.version").value(1));

		mockMvc.perform(get("/api/v1/menu/dishes"))
				.andExpect(jsonPath("$.content[0].available").value(true));
	}

	@Test
	void adminUpdateNoChangeKeepsVersion() throws Exception {
		Category category = saveCategory("Food", "food", true);
		Dish dish = saveDish(category, "Chicken", new BigDecimal("9.00"), true);

		mockMvc.perform(put("/api/v1/admin/dishes/{id}", dish.getId())
						.with(user("admin").roles("ADMIN"))
						.contentType(JSON)
						.content("""
								{"categoryId":%d,"name":"Chicken","description":"Food","price":"9.00"}
								""".formatted(category.getId())))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.version").value(0));
	}

	@Test
	void adminUpdateRejectsVersionConflictAndDeletedDish() throws Exception {
		Category category = saveCategory("Food", "food", true);
		Dish dish = saveDish(category, "Chicken", new BigDecimal("9.00"), true);

		mockMvc.perform(put("/api/v1/admin/dishes/{id}", dish.getId())
						.with(user("admin").roles("ADMIN"))
						.contentType(JSON)
						.content("""
								{"categoryId":%d,"name":"Chicken","price":"9.00","version":999}
								""".formatted(category.getId())))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code").value("DISH_VERSION_CONFLICT"));

		Dish deletedDish = saveDish(category, "Deleted", new BigDecimal("10.00"), true, true);
		mockMvc.perform(put("/api/v1/admin/dishes/{id}", deletedDish.getId())
						.with(user("admin").roles("ADMIN"))
						.contentType(JSON)
						.content("""
								{"categoryId":%d,"name":"Changed","price":"10.00"}
								""".formatted(category.getId())))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.code").value("DISH_NOT_FOUND"));
	}

	@Test
	void adminAvailabilityChangesWithoutUnusedVersion() throws Exception {
		Category category = saveCategory("Food", "food", true);
		Dish dish = saveDish(category, "Chicken", new BigDecimal("9.00"), true);

		mockMvc.perform(patch("/api/v1/admin/dishes/{id}/availability", dish.getId())
						.with(user("admin").roles("ADMIN"))
						.contentType(JSON)
						.content("{\"available\":false}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.available").value(false))
				.andExpect(jsonPath("$.version").value(1));

		mockMvc.perform(get("/api/v1/menu/dishes"))
				.andExpect(jsonPath("$.content", hasSize(0)));
	}

	@Test
	void adminAvailabilitySameValueKeepsVersion() throws Exception {
		Category category = saveCategory("Food", "food", true);
		Dish dish = saveDish(category, "Chicken", new BigDecimal("9.00"), true);

		mockMvc.perform(patch("/api/v1/admin/dishes/{id}/availability", dish.getId())
						.with(user("admin").roles("ADMIN"))
						.contentType(JSON)
						.content("""
								{"available":true,"version":0}
								"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.version").value(0));
	}

	@Test
	void adminAvailabilityRejectsStaleVersionAndDeletedDish() throws Exception {
		Category category = saveCategory("Food", "food", true);
		Dish dish = saveDish(category, "Chicken", new BigDecimal("9.00"), true);

		mockMvc.perform(patch("/api/v1/admin/dishes/{id}/availability", dish.getId())
						.with(user("admin").roles("ADMIN"))
						.contentType(JSON)
						.content("{\"available\":false,\"version\":999}"))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code").value("DISH_VERSION_CONFLICT"));

		Dish deleted = saveDish(category, "Deleted", new BigDecimal("10.00"), true, true);
		mockMvc.perform(patch("/api/v1/admin/dishes/{id}/availability", deleted.getId())
						.with(user("admin").roles("ADMIN"))
						.contentType(JSON)
						.content("{\"available\":true}"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.code").value("DISH_NOT_FOUND"));
	}

	@Test
	void adminDeleteIsLogicalIdempotentAndPublicKeyNotShown() throws Exception {
		Category category = saveCategory("Food", "food", true);
		Dish dish = saveDish(category, "Chicken", new BigDecimal("9.00"), true);

		mockMvc.perform(delete("/api/v1/admin/dishes/{id}", dish.getId())
						.with(user("admin").roles("ADMIN")))
				.andExpect(status().isNoContent());

		mockMvc.perform(get("/api/v1/menu/dishes"))
				.andExpect(jsonPath("$.content", hasSize(0)));

		mockMvc.perform(delete("/api/v1/admin/dishes/{id}", dish.getId())
						.with(user("admin").roles("ADMIN")))
				.andExpect(status().isNoContent());

		mockMvc.perform(get("/api/v1/admin/dishes")
						.with(user("admin").roles("ADMIN")))
				.andExpect(jsonPath("$.totalElements").value(0));

		mockMvc.perform(get("/api/v1/admin/dishes")
						.param("includeDeleted", "true")
						.with(user("admin").roles("ADMIN")))
				.andExpect(jsonPath("$.totalElements").value(1))
				.andExpect(jsonPath("$.content[0].deletedAt").exists());

		mockMvc.perform(get("/api/v1/admin/dishes/" + dish.getId())
						.with(user("admin").roles("ADMIN")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.deletedAt").exists());
	}

	// Admin list tests

	@Test
	void adminListSupportsFiltersSortAndPagination() throws Exception {
		Category category = saveCategory("Food", "food", true);
		Dish chicken = saveDish(category, "Chicken", new BigDecimal("9.00"), true);
		Dish unavailable = saveDish(category, "Pancakes", new BigDecimal("8.00"), false);
		Dish deleted = saveDish(category, "Deleted", new BigDecimal("7.00"), true, true);

		mockMvc.perform(get("/api/v1/admin/dishes")
						.with(user("admin").roles("ADMIN")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content", hasSize(2)))
				.andExpect(jsonPath("$.content[0].name").value("Chicken"))
				.andExpect(jsonPath("$.content[1].name").value("Pancakes"));

		mockMvc.perform(get("/api/v1/admin/dishes")
						.param("includeDeleted", "true")
						.with(user("admin").roles("ADMIN")))
				.andExpect(jsonPath("$.totalElements").value(3))
				.andExpect(jsonPath("$.content[1].name").value("Deleted"));

		mockMvc.perform(get("/api/v1/admin/dishes")
						.param("available", "false")
						.with(user("admin").roles("ADMIN")))
				.andExpect(jsonPath("$.content", hasSize(1)))
				.andExpect(jsonPath("$.content[0].name").value("Pancakes"));

		mockMvc.perform(get("/api/v1/admin/dishes")
						.param("sort", "price,desc")
						.with(user("admin").roles("ADMIN")))
				.andExpect(jsonPath("$.content[0].name").value("Chicken"))
				.andExpect(jsonPath("$.content[1].name").value("Pancakes"));

		mockMvc.perform(get("/api/v1/admin/dishes")
						.param("sort", "description,asc")
						.with(user("admin").roles("ADMIN")))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("INVALID_SORT"));
	}

	// Security and general contract

	@Test
	void securityMatchesSpecifiedBehavior() throws Exception {
		Category category = saveCategory("Food", "food", true);
		saveDish(category, "Chicken", new BigDecimal("9.00"), true);

		mockMvc.perform(get("/api/v1/menu/dishes"))
				.andExpect(status().isOk());

		mockMvc.perform(get("/api/v1/admin/dishes"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("UNAUTHORIZED"));

		mockMvc.perform(get("/api/v1/admin/dishes")
						.with(user("waiter").roles("WAITER")))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.code").value("FORBIDDEN"));

		mockMvc.perform(get("/api/v1/admin/dishes")
						.with(user("manager").roles("MANAGER")))
				.andExpect(status().isOk());

		mockMvc.perform(get("/api/v1/admin/dishes")
						.with(user("admin").roles("ADMIN")))
				.andExpect(status().isOk());
	}

	@Test
	void methodAndMediaErrorsUseProblemDetails() throws Exception {
		mockMvc.perform(post("/api/v1/menu/dishes")
						.with(user("admin").roles("ADMIN"))
						.contentType(JSON)
						.content("{}"))
				.andExpect(status().isMethodNotAllowed())
				.andExpect(jsonPath("$.code").value("METHOD_NOT_ALLOWED"));
	}

	@Test
	void publicIdParsingReturnsValidationError() throws Exception {
		mockMvc.perform(get("/api/v1/menu/dishes/not-a-number"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
				.andExpect(jsonPath("$.errors[0].field").value("id"));
	}

	@Test
	void dishJsonRejectsNumericPrice() throws Exception {
		Category category = saveCategory("Food", "food", true);

		mockMvc.perform(post("/api/v1/admin/dishes")
						.with(user("admin").roles("ADMIN"))
						.contentType(JSON)
						.content("""
								{"categoryId":%d,"name":"Food","price":9.5}
								""".formatted(category.getId())))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));

		mockMvc.perform(post("/api/v1/admin/dishes")
						.with(user("admin").roles("ADMIN"))
						.contentType(JSON)
						.content("""
								{"categoryId":%d,"name":"Food","price":"9.555"}
								""".formatted(category.getId())))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
	}

	@Test
	void dishCreationUsesTheSameTimeForTimestamps() throws Exception {
		Category category = saveCategory("Food", "food", true);

		String response = mockMvc.perform(post("/api/v1/admin/dishes")
						.with(user("admin").roles("ADMIN"))
						.contentType(JSON)
						.content("""
								{"categoryId":%d,"name":"Food","price":"10.00"}
								""".formatted(category.getId())))
				.andReturn()
				.getResponse()
				.getContentAsString();
		String id = JsonPath.read(response, "$.id").toString();
		String createdAt = JsonPath.read(response, "$.createdAt");
		String updatedAt = JsonPath.read(response, "$.updatedAt");
		assertThat(createdAt).isEqualTo(updatedAt);
		assertThat(id).isNotBlank();
	}
}
