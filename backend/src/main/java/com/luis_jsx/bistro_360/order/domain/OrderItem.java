package com.luis_jsx.bistro_360.order.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import com.luis_jsx.bistro_360.menu.domain.Dish;

@Entity
@Table(name = "order_item")
public class OrderItem {

	private static final int MONEY_SCALE = 2;

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "order_id", nullable = false)
	private Order order;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "dish_id", nullable = false)
	private Dish dish;

	@Column(name = "dish_name", nullable = false, length = 120)
	private String dishName;

	@Column(name = "unit_price", nullable = false, precision = 10, scale = 2)
	private BigDecimal unitPrice;

	@Column(nullable = false, columnDefinition = "SMALLINT UNSIGNED")
	private Integer quantity;

	@Column(name = "line_total", nullable = false, precision = 10, scale = 2)
	private BigDecimal lineTotal;

	@Column(length = 255)
	private String notes;

	protected OrderItem() {
	}

	/** Fija el snapshot del plato (nombre y precio) en el momento del alta. */
	public static OrderItem create(Order order, Dish dish, Integer quantity, String notes) {
		OrderItem item = new OrderItem();
		item.order = order;
		item.dish = dish;
		item.dishName = dish.getName();
		item.unitPrice = dish.getPrice().setScale(MONEY_SCALE);
		item.quantity = quantity;
		item.lineTotal = round(item.unitPrice.multiply(BigDecimal.valueOf(quantity)));
		item.notes = notes;
		return item;
	}

	/** El snapshot no cambia: solo se ajusta cantidad/notes y se recalcula la línea. */
	public void update(Integer quantity, String notes) {
		if (quantity != null) {
			this.quantity = quantity;
			this.lineTotal = round(unitPrice.multiply(BigDecimal.valueOf(quantity)));
		}
		if (notes != null) {
			this.notes = notes;
		}
	}

	private static BigDecimal round(BigDecimal value) {
		return value.setScale(MONEY_SCALE, RoundingMode.HALF_UP);
	}

	public Long getId() {
		return id;
	}

	public Order getOrder() {
		return order;
	}

	public Long getOrderId() {
		return order.getId();
	}

	public Long getDishId() {
		return dish.getId();
	}

	public String getDishName() {
		return dishName;
	}

	public BigDecimal getUnitPrice() {
		return unitPrice;
	}

	public Integer getQuantity() {
		return quantity;
	}

	public BigDecimal getLineTotal() {
		return lineTotal;
	}

	public String getNotes() {
		return notes;
	}
}
