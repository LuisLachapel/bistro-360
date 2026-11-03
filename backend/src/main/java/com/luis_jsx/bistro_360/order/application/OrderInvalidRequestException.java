package com.luis_jsx.bistro_360.order.application;

/**
 * Petición inválida de reglas de negocio (canal vs mesa, reserva/customer
 * desconocido, plato no publicable): se responde 400 VALIDATION_ERROR con
 * el campo implicado, al estilo de `InvalidDishCategoryException`.
 */
public class OrderInvalidRequestException extends RuntimeException {

	private final String field;

	public OrderInvalidRequestException(String field, String message) {
		super(message);
		this.field = field;
	}

	public String getField() {
		return field;
	}
}
