package com.luis_jsx.bistro_360.menu.dto;

import java.math.BigDecimal;

import tools.jackson.core.JacksonException;
import tools.jackson.core.JsonParser;
import tools.jackson.core.JsonToken;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.ValueDeserializer;

public class DishCreateRequestDeserializer extends ValueDeserializer<DishCreateRequest> {

	@Override
	public DishCreateRequest deserialize(JsonParser parser, DeserializationContext context) throws JacksonException {
		if (parser.currentToken() != JsonToken.START_OBJECT) {
			return context.reportInputMismatch(DishCreateRequest.class, "must be a JSON object");
		}

		Long categoryId = null;
		String name = null;
		String description = null;
		BigDecimal price = null;
		String imageUrl = null;
		Boolean available = null;

		while (parser.nextToken() != JsonToken.END_OBJECT) {
			if (parser.currentToken() != JsonToken.PROPERTY_NAME) {
				return context.reportInputMismatch(DishCreateRequest.class, "must be a JSON object");
			}
			String field = parser.currentName();
			parser.nextToken();
			switch (field) {
				case "categoryId" -> categoryId = longOrNull(parser, context, field);
				case "name" -> name = stringOrNull(parser, context, field);
				case "description" -> description = stringOrNull(parser, context, field);
				case "price" -> price = decimalOrNull(parser, context, field);
				case "imageUrl" -> imageUrl = stringOrNull(parser, context, field);
				case "available" -> available = booleanOrNull(parser, context, field);
				default -> parser.skipChildren();
			}
		}

		return new DishCreateRequest(categoryId, name, description, price, imageUrl, available);
	}

	private static Long longOrNull(JsonParser parser, DeserializationContext context, String field)
			throws JacksonException {
		if (parser.currentToken() == JsonToken.VALUE_NULL) {
			return null;
		}
		if (parser.currentToken() != JsonToken.VALUE_NUMBER_INT) {
			return context.reportInputMismatch(DishCreateRequest.class, "%s must be an integer", field);
		}
		return parser.getLongValue();
	}

	private static String stringOrNull(JsonParser parser, DeserializationContext context, String field)
			throws JacksonException {
		if (parser.currentToken() == JsonToken.VALUE_NULL) {
			return null;
		}
		if (parser.currentToken() != JsonToken.VALUE_STRING) {
			return context.reportInputMismatch(DishCreateRequest.class, "%s must be a string", field);
		}
		return parser.getString();
	}

	private static Boolean booleanOrNull(JsonParser parser, DeserializationContext context, String field)
			throws JacksonException {
		if (parser.currentToken() == JsonToken.VALUE_NULL) {
			return null;
		}
		if (parser.currentToken() != JsonToken.VALUE_TRUE && parser.currentToken() != JsonToken.VALUE_FALSE) {
			return context.reportInputMismatch(DishCreateRequest.class, "%s must be a boolean", field);
		}
		return parser.getBooleanValue();
	}

	private static BigDecimal decimalOrNull(JsonParser parser, DeserializationContext context, String field)
			throws JacksonException {
		if (parser.currentToken() == JsonToken.VALUE_NULL) {
			return null;
		}
		if (parser.currentToken() != JsonToken.VALUE_STRING) {
			return context.reportInputMismatch(DishCreateRequest.class, "%s must be a decimal string", field);
		}
		String value = parser.getString().trim();
		if (value.isEmpty()) {
			return context.reportInputMismatch(DishCreateRequest.class, "%s must be a decimal string", field);
		}
		try {
			return new BigDecimal(value);
		} catch (NumberFormatException ex) {
			return context.reportInputMismatch(DishCreateRequest.class, "%s must be a decimal string", field);
		}
	}
}
