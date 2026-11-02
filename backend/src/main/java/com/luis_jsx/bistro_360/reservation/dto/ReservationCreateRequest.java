package com.luis_jsx.bistro_360.reservation.dto;

import java.time.LocalDate;
import java.time.LocalTime;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ReservationCreateRequest(
		@NotNull LocalDate date,
		@NotNull LocalTime startTime,
		@NotNull @Min(1) @Max(100) Integer partySize,
		@Size(max = 500) String notes,
		@NotNull @Valid ReservationCustomerRequest customer) {
}
