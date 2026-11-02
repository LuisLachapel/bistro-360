package com.luis_jsx.bistro_360.dining.application;

import org.springframework.stereotype.Component;

import com.luis_jsx.bistro_360.dining.domain.OpeningHours;
import com.luis_jsx.bistro_360.dining.dto.OpeningHoursResponse;

@Component
public final class OpeningHoursMapper {

	private OpeningHoursMapper() {
	}

	public static OpeningHoursResponse toResponse(OpeningHours hours) {
		return new OpeningHoursResponse(
				hours.getId(),
				hours.getDayOfWeek(),
				hours.getOpensAt(),
				hours.getClosesAt(),
				hours.isCrossesMidnight(),
				hours.isActive(),
				hours.getVersion());
	}
}
