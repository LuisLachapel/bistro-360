package com.luis_jsx.bistro_360.reservation.application;

import org.springframework.stereotype.Component;

import com.luis_jsx.bistro_360.dining.domain.OpeningHours;
import com.luis_jsx.bistro_360.reservation.domain.Customer;
import com.luis_jsx.bistro_360.reservation.domain.Reservation;
import com.luis_jsx.bistro_360.reservation.domain.ReservationTable;
import com.luis_jsx.bistro_360.reservation.dto.ReservationCustomerView;
import com.luis_jsx.bistro_360.reservation.dto.ReservationResponse;
import com.luis_jsx.bistro_360.reservation.dto.ReservationTableResponse;

import java.util.List;
import java.util.Map;

@Component
public class ReservationMapper {

	public ReservationResponse toResponse(Reservation reservation, List<ReservationTable> tables,
			Map<Long, String> tableCodes) {
		Customer customer = reservation.getCustomer();
		return new ReservationResponse(
				reservation.getId(),
				reservation.getCode(),
				reservation.getReservationDate(),
				reservation.getStartTime(),
				reservation.getEndTime(),
				reservation.isCrossesMidnight(),
				reservation.getPartySize(),
				reservation.getStatus().name(),
				reservation.getNotes(),
				reservation.getHoldExpiresAt(),
				reservation.getCancelledAt(),
				reservation.getCreatedAt(),
				reservation.getUpdatedAt(),
				reservation.getVersion(),
				new ReservationCustomerView(customer.getId(), customer.getFullName(), customer.getEmail(),
						customer.getPhone()),
				tables.stream()
						.map(link -> {
							String code = tableCodes.get(link.getTableId());
							return new ReservationTableResponse(link.getTableId(), code);
						})
						.toList());
	}
}
