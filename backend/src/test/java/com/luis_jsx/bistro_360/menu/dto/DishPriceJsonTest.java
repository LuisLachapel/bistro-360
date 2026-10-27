package com.luis_jsx.bistro_360.menu.dto;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

class DishPriceJsonTest {

	private final ObjectMapper objectMapper = new ObjectMapper();

	@Test
	void createRequestAcceptsPriceAsString() {
		DishCreateRequest request = objectMapper.readValue("""
				{"categoryId":3,"name":"Food","price":"12.5"}
				""", DishCreateRequest.class);

		assertThat(request.price()).isEqualByComparingTo("12.50");
	}

	@Test
	void createRequestRejectsPriceAsNumber() {
		assertThatThrownBy(() -> objectMapper.readValue(
				"""
				{"categoryId":3,"name":"Food","price":12.5}
				""", DishCreateRequest.class))
				.isInstanceOf(JacksonException.class)
				.hasMessageContaining("price must be a decimal string");
	}

	@Test
	void updateRequestAcceptsPriceAsString() {
		DishUpdateRequest request = objectMapper.readValue("""
				{"categoryId":3,"name":"Food","price":"0.01"}
				""", DishUpdateRequest.class);

		assertThat(request.price()).isEqualByComparingTo("0.01");
	}

	@Test
	void updateRequestRejectsPriceAsNumber() {
		assertThatThrownBy(() -> objectMapper.readValue(
				"""
				{"categoryId":3,"name":"Food","price":1}
				""", DishUpdateRequest.class))
				.isInstanceOf(JacksonException.class)
				.hasMessageContaining("price must be a decimal string");
	}
}
