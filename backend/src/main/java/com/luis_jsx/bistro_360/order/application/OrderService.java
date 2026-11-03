package com.luis_jsx.bistro_360.order.application;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Set;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import com.luis_jsx.bistro_360.auth.application.InvalidCredentialsException;
import com.luis_jsx.bistro_360.auth.domain.User;
import com.luis_jsx.bistro_360.auth.domain.UserRepository;
import com.luis_jsx.bistro_360.common.dto.PageResponse;
import com.luis_jsx.bistro_360.common.error.InvalidSortException;
import com.luis_jsx.bistro_360.config.settings.domain.RestaurantConfig;
import com.luis_jsx.bistro_360.config.settings.domain.RestaurantConfigRepository;
import com.luis_jsx.bistro_360.dining.application.TableNotFoundException;
import com.luis_jsx.bistro_360.dining.application.TableOccupiedException;
import com.luis_jsx.bistro_360.dining.domain.RestaurantTable;
import com.luis_jsx.bistro_360.dining.domain.RestaurantTableRepository;
import com.luis_jsx.bistro_360.dining.domain.TableOccupancy;
import com.luis_jsx.bistro_360.dining.domain.TableOccupancyRepository;
import com.luis_jsx.bistro_360.menu.application.DishNotFoundException;
import com.luis_jsx.bistro_360.menu.domain.Category;
import com.luis_jsx.bistro_360.menu.domain.Dish;
import com.luis_jsx.bistro_360.menu.domain.DishRepository;
import com.luis_jsx.bistro_360.order.domain.Order;
import com.luis_jsx.bistro_360.order.domain.OrderItem;
import com.luis_jsx.bistro_360.order.domain.OrderItemRepository;
import com.luis_jsx.bistro_360.order.domain.OrderRepository;
import com.luis_jsx.bistro_360.order.dto.OrderCancelRequest;
import com.luis_jsx.bistro_360.order.dto.OrderCreateRequest;
import com.luis_jsx.bistro_360.order.dto.OrderDetailResponse;
import com.luis_jsx.bistro_360.order.dto.OrderItemCreateRequest;
import com.luis_jsx.bistro_360.order.dto.OrderItemResponse;
import com.luis_jsx.bistro_360.order.dto.OrderItemUpdateRequest;
import com.luis_jsx.bistro_360.order.dto.OrderResponse;
import com.luis_jsx.bistro_360.order.domain.Order.Channel;
import com.luis_jsx.bistro_360.reservation.domain.ReservationRepository;

import java.time.Clock;

@Service
public class OrderService {

	private static final Set<String> SORTABLE_FIELDS = Set.of(
			"id", "openedAt", "closedAt", "businessDate", "channel", "status");

	private static final Set<Channel> TABLE_REQUIRED_CHANNELS = Set.of(Channel.TAKEOUT, Channel.DELIVERY);

	private final OrderRepository orderRepository;
	private final OrderItemRepository orderItemRepository;
	private final RestaurantTableRepository tableRepository;
	private final TableOccupancyRepository occupancyRepository;
	private final DishRepository dishRepository;
	private final RestaurantConfigRepository configRepository;
	private final UserRepository userRepository;
	private final ReservationRepository reservationRepository;
	private final com.luis_jsx.bistro_360.reservation.domain.CustomerRepository customerRepository;
	private final Clock clock;

	public OrderService(OrderRepository orderRepository, OrderItemRepository orderItemRepository,
			RestaurantTableRepository tableRepository, TableOccupancyRepository occupancyRepository,
			DishRepository dishRepository, RestaurantConfigRepository configRepository,
			UserRepository userRepository, ReservationRepository reservationRepository,
			com.luis_jsx.bistro_360.reservation.domain.CustomerRepository customerRepository, Clock clock) {
		this.orderRepository = orderRepository;
		this.orderItemRepository = orderItemRepository;
		this.tableRepository = tableRepository;
		this.occupancyRepository = occupancyRepository;
		this.dishRepository = dishRepository;
		this.configRepository = configRepository;
		this.userRepository = userRepository;
		this.reservationRepository = reservationRepository;
		this.customerRepository = customerRepository;
		this.clock = clock;
	}

	// --- Apertura (walk-in incluido: DINE_IN + tableId sin reserva) ---

	@Transactional(isolation = Isolation.READ_COMMITTED)
	public OrderResponse open(OrderCreateRequest request, String creatorEmail) {
		validateChannelVsTable(request.channel(), request.tableId());

		User creator = resolveCreator(creatorEmail);
		LocalDateTime now = LocalDateTime.now(clock);
		Long customerId = validateCustomerId(request.customerId());
		Long reservationId = validateReservationId(request.reservationId());

		Order order;
		if (request.channel() == Channel.DINE_IN) {
			// El FOR UPDATE de la fila de mesa evita alternar ocupación y pedido en carreras;
			// la UNIQUE (open_table_id) es la garantía de un solo OPEN a nivel de motor.
			order = openDineIn(creator, reservationId, customerId, request.tableId(), now);
		} else {
			order = Order.open(creator, reservationId, null, customerId, request.channel(), now);
			order = orderRepository.saveAndFlush(order);
		}
		return toResponse(order);
	}

	private Order openDineIn(User creator, Long reservationId, Long customerId, Long tableId, LocalDateTime now) {
		RestaurantTable table = tableRepository.lockById(tableId).orElseThrow(TableNotFoundException::new);
		if (!table.getActive()) {
			throw new TableNotFoundException();
		}
		if (!table.isAvailable()) {
			throw new TableOccupiedException();
		}
		if (orderRepository.findOpenDineInByTableId(tableId).isPresent()) {
			throw new OrderAlreadyOpenException();
		}

		Order order = Order.open(creator, reservationId, table, customerId, Channel.DINE_IN, now);
		try {
			order = orderRepository.saveAndFlush(order);
		} catch (DataIntegrityViolationException ex) {
			// UNIQUE (open_table_id): otro pedido gano la carrera por la mesa.
			throw new OrderAlreadyOpenException();
		}

		linkOrCreateOccupancy(order, table, reservationId, now);
		return order;
	}

	/**
	 * El endpoint de ocupación de Fase 4 mantiene su contrato (exige `reservationId`):
	 * el walk-in entra por aquí, gestionando la fila directamente.
	 */
	private void linkOrCreateOccupancy(Order order, RestaurantTable table, Long reservationId, LocalDateTime now) {
		TableOccupancy occupancy = occupancyRepository
				.findFirstByTable_IdAndReleasedAtIsNullOrderBySeatedAtDesc(table.getId())
				.orElse(null);
		if (occupancy == null) {
			occupancy = TableOccupancy.seat(table, reservationId, order.getId(), now, null);
			try {
				// La fila nueva compite por UNIQUE (active_table_id) con cualquier ocupación paralela.
				occupancyRepository.saveAndFlush(occupancy);
			} catch (DataIntegrityViolationException ex) {
				occupancy = occupancyRepository
						.findFirstByTable_IdAndReleasedAtIsNullOrderBySeatedAtDesc(table.getId())
						.orElseThrow(TableOccupiedException::new);
			}
		}
		if (occupancy.getOrderId() == null || !order.getId().equals(occupancy.getOrderId())) {
			// El pedido enlaza la ocupación activa de la mesa (reserva/walk-in); los pedidos
			// cerrados/cancelados liberan la ocupación, así que el `order_id` enlazado siempre
			// es un pedido vivo o cancelado de la misma mesa.
			occupancy.linkOrder(order.getId());
			occupancyRepository.saveAndFlush(occupancy);
		}
	}

	void validateChannelVsTable(Channel channel, Long tableId) {
		if (channel == Channel.DINE_IN && tableId == null) {
			throw new OrderInvalidRequestException("tableId", "Dine-in orders require a table");
		}
		if (TABLE_REQUIRED_CHANNELS.contains(channel) && tableId != null) {
			throw new OrderInvalidRequestException("tableId", channel + " orders do not accept a table");
		}
	}

	private Long validateReservationId(Long reservationId) {
		if (reservationId != null && !reservationRepository.existsById(reservationId)) {
			throw new OrderInvalidRequestException("reservationId", "Reservation does not exist");
		}
		return reservationId;
	}

	private Long validateCustomerId(Long customerId) {
		if (customerId != null && !customerRepository.existsById(customerId)) {
			throw new OrderInvalidRequestException("customerId", "Customer does not exist");
		}
		return customerId;
	}

	private User resolveCreator(String creatorEmail) {
		if (creatorEmail == null || creatorEmail.isBlank()) {
			throw new InvalidCredentialsException();
		}
		return userRepository.findByEmail(creatorEmail.toLowerCase()).orElseThrow(InvalidCredentialsException::new);
	}

	// --- Listado / detalle ---

	@Transactional(readOnly = true)
	public PageResponse<OrderResponse> list(Order.Status status, LocalDate businessDate, Long tableId,
			Channel channel, Pageable pageable) {
		Page<Order> page = orderRepository.searchAdmin(status, businessDate, tableId, channel,
				sorted(pageable));
		return PageResponse.from(page.map(this::toResponse));
	}

	@Transactional(readOnly = true)
	public OrderDetailResponse detail(Long id) {
		Order order = load(id);
		return toDetail(order, orderItemRepository.findByOrderId(id));
	}

	// --- Líneas con snapshot y totales recalculados ---

	@Transactional(isolation = Isolation.READ_COMMITTED)
	public OrderItemResponse addItem(Long orderId, OrderItemCreateRequest request) {
		Order order = requireOpen(orderId);
		Dish dish = loadPublicDish(request.dishId());
		OrderItem item = orderItemRepository.saveAndFlush(
				OrderItem.create(order, dish, request.quantity(), request.notes()));
		recalculateAndSave(order);
		return toItemResponse(item);
	}

	@Transactional(isolation = Isolation.READ_COMMITTED)
	public OrderDetailResponse updateItem(Long orderId, Long itemId, OrderItemUpdateRequest request) {
		if (request.quantity() == null && request.notes() == null) {
			throw new OrderInvalidRequestException("request", "quantity or notes is required");
		}
		Order order = requireOpen(orderId);
		OrderItem item = loadItem(orderId, itemId);
		item.update(request.quantity(), request.notes());
		recalculateAndSave(order);
		return toDetail(order, orderItemRepository.findByOrderId(orderId));
	}

	@Transactional(isolation = Isolation.READ_COMMITTED)
	public OrderDetailResponse removeItem(Long orderId, Long itemId) {
		Order order = requireOpen(orderId);
		OrderItem item = loadItem(orderId, itemId);
		orderItemRepository.delete(item);
		orderItemRepository.flush();
		recalculateAndSave(order);
		return toDetail(order, orderItemRepository.findByOrderId(orderId));
	}

	private RestaurantConfig config() {
		return configRepository.findAll().iterator().next();
	}

	private void recalculateAndSave(Order order) {
		RestaurantConfig config = config();
		order.recalculateTotals(orderItemRepository.sumLineTotalByOrderId(order.getId()),
				config.getTaxRate(), config.getTipRate());
		try {
			orderRepository.saveAndFlush(order);
		} catch (OptimisticLockingFailureException ex) {
			throw new OrderTransitionException("The order was modified concurrently");
		}
	}

	private Dish loadPublicDish(Long dishId) {
		Dish dish = dishRepository.findById(dishId).orElseThrow(DishNotFoundException::new);
		if (!publishable(dish)) {
			throw new OrderInvalidRequestException("dishId", "Dish is not available");
		}
		return dish;
	}

	private boolean publishable(Dish dish) {
		Category category = dish.getCategory();
		return dish.isAvailable() && !dish.isDeleted() && category != null && category.isActive();
	}

	// --- Cierre / cancelación sobre pedidos OPEN ---

	@Transactional(isolation = Isolation.READ_COMMITTED)
	public OrderResponse close(Long id) {
		Order order = requireOpen(id);
		RestaurantConfig config = config();
		order.recalculateTotals(orderItemRepository.sumLineTotalByOrderId(id),
				config.getTaxRate(), config.getTipRate());
		LocalDateTime closedAt = LocalDateTime.now(clock);
		order.close(closedAt, businessDate(closedAt, config));
		// §6.12: cerrar el pedido libera la ocupación que lo enlaza.
		if (order.getTableId() != null) {
			Long orderId = order.getId();
			occupancyRepository.findFirstByTable_IdAndReleasedAtIsNullOrderBySeatedAtDesc(order.getTableId())
					.filter(occupancy -> orderId.equals(occupancy.getOrderId()))
					.ifPresent(occupancy -> occupancy.release(closedAt));
		}
		try {
			order = orderRepository.saveAndFlush(order);
		} catch (OptimisticLockingFailureException ex) {
			throw new OrderTransitionException("The order was modified concurrently");
		}
		return toResponse(order);
	}

	@Transactional(isolation = Isolation.READ_COMMITTED)
	public OrderResponse cancel(Long id, OrderCancelRequest request) {
		Order order = requireOpen(id);
		// §6.12: solo cerrar/transferir/liberar la mesa toca la ocupación; cancelar no.
		order.cancel(LocalDateTime.now(clock), request.cancelReason());
		try {
			order = orderRepository.saveAndFlush(order);
		} catch (OptimisticLockingFailureException ex) {
			throw new OrderTransitionException("The order was modified concurrently");
		}
		return toResponse(order);
	}

	private LocalDate businessDate(LocalDateTime closedAtUtc, RestaurantConfig config) {
		return closedAtUtc.atOffset(java.time.ZoneOffset.UTC)
				.atZoneSameInstant(ZoneId.of(config.getTimezone()))
				.toLocalDate();
	}

	private Order requireOpen(Long id) {
		Order order = load(id);
		if (!order.isOpen()) {
			throw new OrderTransitionException("Order is not open");
		}
		return order;
	}

	private OrderItem loadItem(Long orderId, Long itemId) {
		return orderItemRepository.findByIdAndOrderId(itemId, orderId).orElseThrow(OrderItemNotFoundException::new);
	}

	private Order load(Long id) {
		return orderRepository.findById(id).orElseThrow(OrderNotFoundException::new);
	}

	/** Orden administrativo whitelist: `openedAt` descendente por defecto con `id` de desempate. */
	private Pageable sorted(Pageable pageable) {
		for (Sort.Order order : pageable.getSort()) {
			if (!SORTABLE_FIELDS.contains(order.getProperty())) {
				throw new InvalidSortException("Invalid sort field");
			}
		}
		Sort raw = pageable.getSort().isSorted() ? pageable.getSort()
				: Sort.by(Sort.Direction.DESC, "openedAt");
		return PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(),
				raw.and(Sort.by(Sort.Direction.ASC, "id")));
	}

	// --- Mapeos (contador delgado: sin resumen extra en listado) ---

	private OrderResponse toResponse(Order order) {
		return new OrderResponse(
				order.getId(),
				order.getChannel().name(),
				order.getStatus().name(),
				order.getReservationId(),
				order.getTableId(),
				order.getCustomerId(),
				order.getOpenedAt(),
				order.getClosedAt(),
				order.getBusinessDate(),
				order.getSubtotal(),
				order.getTax(),
				order.getTip(),
				order.getTotal(),
				order.getCancelledAt(),
				order.getCancelReason(),
				order.getVersion());
	}

	private OrderDetailResponse toDetail(Order order, List<OrderItem> items) {
		return new OrderDetailResponse(
				order.getId(),
				order.getChannel().name(),
				order.getStatus().name(),
				order.getReservationId(),
				order.getTableId(),
				order.getCustomerId(),
				order.getOpenedAt(),
				order.getClosedAt(),
				order.getBusinessDate(),
				order.getSubtotal(),
				order.getTax(),
				order.getTip(),
				order.getTotal(),
				order.getVersion(),
				items.stream().map(this::toItemResponse).toList());
	}

	private OrderItemResponse toItemResponse(OrderItem item) {
		return new OrderItemResponse(
				item.getId(),
				item.getDishId(),
				item.getDishName(),
				item.getUnitPrice(),
				item.getQuantity(),
				item.getLineTotal(),
				item.getNotes());
	}
}
