package com.luis_jsx.bistro_360.order.api;

import java.net.URI;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import com.luis_jsx.bistro_360.common.dto.PageResponse;
import com.luis_jsx.bistro_360.order.application.OrderService;
import com.luis_jsx.bistro_360.order.domain.Order.Channel;
import com.luis_jsx.bistro_360.order.domain.Order.Status;
import com.luis_jsx.bistro_360.order.dto.OrderCancelRequest;
import com.luis_jsx.bistro_360.order.dto.OrderCreateRequest;
import com.luis_jsx.bistro_360.order.dto.OrderDetailResponse;
import com.luis_jsx.bistro_360.order.dto.OrderItemCreateRequest;
import com.luis_jsx.bistro_360.order.dto.OrderItemResponse;
import com.luis_jsx.bistro_360.order.dto.OrderItemUpdateRequest;
import com.luis_jsx.bistro_360.order.dto.OrderResponse;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/admin/orders")
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Orders", description = "Order lifecycle: open, items, close and cancel")
public class OrderController {

	private final OrderService orderService;

	public OrderController(OrderService orderService) {
		this.orderService = orderService;
	}

	@PostMapping
	@PreAuthorize("hasAnyRole('ADMIN','MANAGER','WAITER')")
	@Operation(summary = "Open an order (dine-in walks-in an occupancy when the table is free)")
	public ResponseEntity<OrderResponse> open(@Valid @RequestBody OrderCreateRequest request,
			@AuthenticationPrincipal Jwt jwt) {
		OrderResponse response = orderService.open(request, email(jwt));
		URI location = ServletUriComponentsBuilder.fromCurrentContextPath()
				.path("/api/v1/admin/orders/{id}")
				.buildAndExpand(response.id())
				.toUri();
		return ResponseEntity.created(location).body(response);
	}

	@GetMapping
	@PreAuthorize("hasAnyRole('ADMIN','MANAGER','WAITER')")
	@Operation(summary = "Administrative order search")
	public PageResponse<OrderResponse> list(
			@RequestParam(required = false) Status status,
			@RequestParam(required = false) @org.springframework.format.annotation.DateTimeFormat(
					iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE) java.time.LocalDate businessDate,
			@RequestParam(required = false) Long tableId,
			@RequestParam(required = false) Channel channel,
			@PageableDefault(sort = "openedAt", direction = Sort.Direction.DESC) Pageable pageable) {
		return orderService.list(status, businessDate, tableId, channel, pageable);
	}

	@GetMapping("/{id}")
	@PreAuthorize("hasAnyRole('ADMIN','MANAGER','WAITER')")
	@Operation(summary = "Order detail with lines")
	public OrderDetailResponse detail(@PathVariable Long id) {
		return orderService.detail(id);
	}

	@PostMapping("/{id}/items")
	@PreAuthorize("hasAnyRole('ADMIN','MANAGER','WAITER')")
	@Operation(summary = "Add an order line (snapshot of dish name and price)")
	public ResponseEntity<OrderDetailResponse> addItem(@PathVariable Long id,
			@Valid @RequestBody OrderItemCreateRequest request) {
		OrderItemResponse item = orderService.addItem(id, request);
		URI location = ServletUriComponentsBuilder.fromCurrentContextPath()
				.path("/api/v1/admin/orders/{id}/items/{itemId}")
				.buildAndExpand(id, item.id())
				.toUri();
		return ResponseEntity.created(location).body(orderService.detail(id));
	}

	@PatchMapping("/{id}/items/{itemId}")
	@PreAuthorize("hasAnyRole('ADMIN','MANAGER','WAITER')")
	@Operation(summary = "Change quantity or notes of an order line")
	public OrderDetailResponse updateItem(@PathVariable Long id, @PathVariable Long itemId,
			@Valid @RequestBody OrderItemUpdateRequest request) {
		return orderService.updateItem(id, itemId, request);
	}

	@org.springframework.web.bind.annotation.DeleteMapping("/{id}/items/{itemId}")
	@PreAuthorize("hasAnyRole('ADMIN','MANAGER','WAITER')")
	@Operation(summary = "Remove an order line")
	public OrderDetailResponse removeItem(@PathVariable Long id, @PathVariable Long itemId) {
		return orderService.removeItem(id, itemId);
	}

	@PostMapping("/{id}/close")
	@PreAuthorize("hasAnyRole('ADMIN','MANAGER')")
	@Operation(summary = "Close the sale (freezes amounts and sets business_date)")
	public OrderResponse close(@PathVariable Long id) {
		return orderService.close(id);
	}

	@PostMapping("/{id}/cancel")
	@PreAuthorize("hasAnyRole('ADMIN','MANAGER')")
	@Operation(summary = "Cancel an open order with a reason")
	public OrderResponse cancel(@PathVariable Long id, @Valid @RequestBody OrderCancelRequest request) {
		return orderService.cancel(id, request);
	}

	private String email(Jwt jwt) {
		return jwt == null ? null : jwt.getClaimAsString("email");
	}
}
