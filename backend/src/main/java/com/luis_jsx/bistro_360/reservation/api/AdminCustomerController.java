package com.luis_jsx.bistro_360.reservation.api;

import java.util.Set;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.luis_jsx.bistro_360.common.dto.PageResponse;
import com.luis_jsx.bistro_360.common.error.InvalidSortException;
import com.luis_jsx.bistro_360.reservation.application.CustomerService;
import com.luis_jsx.bistro_360.reservation.domain.Customer;
import com.luis_jsx.bistro_360.reservation.domain.CustomerRepository;
import com.luis_jsx.bistro_360.reservation.domain.ReservationRepository;
import com.luis_jsx.bistro_360.reservation.dto.CustomerResponse;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/api/v1/admin/customers")
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Admin customers", description = "Reservation customers (read-only)")
public class AdminCustomerController {

	private static final Set<String> ALLOWED_SORT_FIELDS = Set.of("id", "fullName", "email", "createdAt");

	private final CustomerRepository customerRepository;
	private final ReservationRepository reservationRepository;

	public AdminCustomerController(CustomerRepository customerRepository,
			ReservationRepository reservationRepository) {
		this.customerRepository = customerRepository;
		this.reservationRepository = reservationRepository;
	}

	@GetMapping
	@org.springframework.security.access.prepost.PreAuthorize("hasAnyRole('ADMIN','MANAGER','HOST')")
	@Operation(summary = "List customers with pagination and q filter")
	public PageResponse<CustomerResponse> list(
			@PageableDefault(size = 20, sort = "fullName", direction = Sort.Direction.ASC) Pageable pageable,
			@RequestParam(required = false) String q) {
		Sort sort = adminSort(pageable);
		Page<Customer> page = customerRepository.searchAdmin(normalize(q),
				PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), sort));
		return PageResponse.from(page.map(this::toResponse));
	}

	private CustomerResponse toResponse(Customer customer) {
		return new CustomerResponse(
				customer.getId(),
				customer.getFullName(),
				customer.getEmail(),
				customer.getPhone(),
				customer.getVersion(),
				customer.getCreatedAt(),
				customer.getUpdatedAt(),
				reservationRepository.countByCustomerId(customer.getId()));
	}

	private static Sort adminSort(Pageable pageable) {
		for (Sort.Order order : pageable.getSort()) {
			if (!ALLOWED_SORT_FIELDS.contains(order.getProperty())) {
				throw new InvalidSortException("Invalid sort field");
			}
		}
		Sort sort = pageable.getSort().isSorted() ? pageable.getSort()
				: Sort.by(Sort.Direction.ASC, "fullName");
		return sort.and(Sort.by(Sort.Direction.ASC, "id"));
	}

	private static String normalize(String q) {
		if (q == null || q.isBlank()) {
			return null;
		}
		return "%" + q.trim().toLowerCase() + "%";
	}
}
