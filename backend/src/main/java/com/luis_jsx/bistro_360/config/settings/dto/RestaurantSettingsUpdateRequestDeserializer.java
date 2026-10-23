package com.luis_jsx.bistro_360.config.settings.dto;

import java.math.BigDecimal;

import tools.jackson.core.JacksonException;
import tools.jackson.core.JsonParser;
import tools.jackson.core.JsonToken;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.ValueDeserializer;

public class RestaurantSettingsUpdateRequestDeserializer
		extends ValueDeserializer<RestaurantSettingsUpdateRequest> {

	@Override
	public RestaurantSettingsUpdateRequest deserialize(JsonParser parser, DeserializationContext context)
			throws JacksonException {
		if (parser.currentToken() != JsonToken.START_OBJECT) {
			return context.reportInputMismatch(RestaurantSettingsUpdateRequest.class, "must be a JSON object");
		}

		String timezone = null;
		String currency = null;
		Integer slotMinutes = null;
		Integer mealDurationMinutes = null;
		Integer reservationHoldMinutes = null;
		Integer cancellationWindowHours = null;
		BigDecimal taxRate = null;
		BigDecimal tipRate = null;
		Integer version = null;

		while (parser.nextToken() != JsonToken.END_OBJECT) {
			if (parser.currentToken() != JsonToken.PROPERTY_NAME) {
				return context.reportInputMismatch(RestaurantSettingsUpdateRequest.class,
						"must be a JSON object");
			}
			String field = parser.currentName();
			parser.nextToken();
			switch (field) {
				case "timezone" -> timezone = stringOrNull(parser, context, field);
				case "currency" -> currency = stringOrNull(parser, context, field);
				case "slotMinutes" -> slotMinutes = intOrNull(parser, context, field);
				case "mealDurationMinutes" -> mealDurationMinutes = intOrNull(parser, context, field);
				case "reservationHoldMinutes" -> reservationHoldMinutes = intOrNull(parser, context, field);
				case "cancellationWindowHours" -> cancellationWindowHours = intOrNull(parser, context, field);
				case "taxRate" -> taxRate = decimalOrNull(parser, context, field);
				case "tipRate" -> tipRate = decimalOrNull(parser, context, field);
				case "version" -> version = intOrNull(parser, context, field);
				default -> parser.skipChildren();
			}
		}

		return new RestaurantSettingsUpdateRequest(
				timezone,
				currency,
				slotMinutes,
				mealDurationMinutes,
				reservationHoldMinutes,
				cancellationWindowHours,
				taxRate,
				tipRate,
				version);
	}

	private static String stringOrNull(JsonParser parser, DeserializationContext context, String field)
			throws JacksonException {
		if (parser.currentToken() == JsonToken.VALUE_NULL) {
			return null;
		}
		if (parser.currentToken() != JsonToken.VALUE_STRING) {
			return context.reportInputMismatch(RestaurantSettingsUpdateRequest.class,
					"%s must be a string", field);
		}
		return parser.getString();
	}

	private static Integer intOrNull(JsonParser parser, DeserializationContext context, String field)
			throws JacksonException {
		if (parser.currentToken() == JsonToken.VALUE_NULL) {
			return null;
		}
		if (parser.currentToken() != JsonToken.VALUE_NUMBER_INT) {
			return context.reportInputMismatch(RestaurantSettingsUpdateRequest.class,
					"%s must be an integer", field);
		}
		return parser.getIntValue();
	}

	private static BigDecimal decimalOrNull(JsonParser parser, DeserializationContext context, String field)
			throws JacksonException {
		if (parser.currentToken() == JsonToken.VALUE_NULL) {
			return null;
		}
		if (parser.currentToken() != JsonToken.VALUE_STRING) {
			return context.reportInputMismatch(RestaurantSettingsUpdateRequest.class,
					"%s must be a decimal string", field);
		}
		String value = parser.getString().trim();
		if (value.isEmpty()) {
			return context.reportInputMismatch(RestaurantSettingsUpdateRequest.class,
					"%s must be a decimal string", field);
		}
		try {
			return new BigDecimal(value);
		} catch (NumberFormatException ex) {
			return context.reportInputMismatch(RestaurantSettingsUpdateRequest.class,
					"%s must be a decimal string", field);
		}
	}
}
