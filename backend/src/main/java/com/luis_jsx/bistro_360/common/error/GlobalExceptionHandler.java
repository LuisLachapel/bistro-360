package com.luis_jsx.bistro_360.common.error;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import com.luis_jsx.bistro_360.auth.application.InvalidCredentialsException;
import com.luis_jsx.bistro_360.auth.application.InvalidRoleException;
import com.luis_jsx.bistro_360.auth.application.LastAdminProtectedException;
import com.luis_jsx.bistro_360.auth.application.RefreshTokenInvalidException;
import com.luis_jsx.bistro_360.auth.application.RefreshTokenReusedException;
import com.luis_jsx.bistro_360.auth.application.UserConflictException;
import com.luis_jsx.bistro_360.auth.application.UserEmailTakenException;
import com.luis_jsx.bistro_360.auth.application.UserNotFoundException;
import com.luis_jsx.bistro_360.auth.application.UserVersionConflictException;
import com.luis_jsx.bistro_360.config.settings.application.SettingsConflictException;
import com.luis_jsx.bistro_360.config.settings.application.SettingsNotFoundException;
import com.luis_jsx.bistro_360.config.settings.application.SettingsVersionConflictException;
import com.luis_jsx.bistro_360.dining.application.OccupancyNotFoundException;
import com.luis_jsx.bistro_360.dining.application.OpeningHoursConflictException;
import com.luis_jsx.bistro_360.dining.application.OpeningHoursNotFoundException;
import com.luis_jsx.bistro_360.dining.application.TableCodeTakenException;
import com.luis_jsx.bistro_360.dining.application.TableNotFoundException;
import com.luis_jsx.bistro_360.dining.application.TableOccupiedException;
import com.luis_jsx.bistro_360.dining.application.TableVersionConflictException;
import com.luis_jsx.bistro_360.menu.application.CategoryNameTakenException;
import com.luis_jsx.bistro_360.menu.application.CategoryNotFoundException;
import com.luis_jsx.bistro_360.menu.application.CategorySlugTakenException;
import com.luis_jsx.bistro_360.menu.application.CategoryVersionConflictException;
import com.luis_jsx.bistro_360.menu.application.DishConflictException;
import com.luis_jsx.bistro_360.menu.application.DishNotFoundException;
import com.luis_jsx.bistro_360.menu.application.DishVersionConflictException;
import com.luis_jsx.bistro_360.menu.application.InvalidDishCategoryException;
import com.luis_jsx.bistro_360.order.application.OrderAlreadyOpenException;
import com.luis_jsx.bistro_360.order.application.OrderInvalidRequestException;
import com.luis_jsx.bistro_360.order.application.OrderItemNotFoundException;
import com.luis_jsx.bistro_360.order.application.OrderNotFoundException;
import com.luis_jsx.bistro_360.order.application.OrderTransitionException;
import com.luis_jsx.bistro_360.report.application.ReportInvalidRequestException;
import com.luis_jsx.bistro_360.reservation.application.BusinessRuleViolationException;
import com.luis_jsx.bistro_360.reservation.application.IdempotencyInProgressException;
import com.luis_jsx.bistro_360.reservation.application.IdempotencyKeyReuseException;
import com.luis_jsx.bistro_360.reservation.application.InvalidContactException;
import com.luis_jsx.bistro_360.reservation.application.InvalidCustomerContactException;
import com.luis_jsx.bistro_360.reservation.application.MissingIdempotencyKeyException;
import com.luis_jsx.bistro_360.reservation.application.ReservationVersionConflictException;
import com.luis_jsx.bistro_360.reservation.domain.exception.CustomerNotFoundException;
import com.luis_jsx.bistro_360.reservation.domain.exception.HoldExpiredException;
import com.luis_jsx.bistro_360.reservation.domain.exception.OutOfOperatingHoursException;
import com.luis_jsx.bistro_360.reservation.domain.exception.ReservationNotFoundException;
import com.luis_jsx.bistro_360.reservation.domain.exception.ReservationTransitionException;
import com.luis_jsx.bistro_360.reservation.domain.exception.SlotTakenException;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;

@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

	private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);
	private static final String VALIDATION_ERROR = "VALIDATION_ERROR";
	private static final String INTERNAL_ERROR = "INTERNAL_ERROR";

	private final ProblemDetailsFactory problems;

	public GlobalExceptionHandler(ProblemDetailsFactory problems) {
		this.problems = problems;
	}

	@Override
	protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException ex,
			HttpHeaders headers, HttpStatusCode status, WebRequest request) {
		ProblemDetail problem = problems.create(HttpStatus.BAD_REQUEST, VALIDATION_ERROR, "Validation failed", request);
		List<FieldErrorDetail> errors = new ArrayList<>();
		for (FieldError fieldError : ex.getBindingResult().getFieldErrors()) {
			errors.add(new FieldErrorDetail(fieldError.getField(), message(fieldError.getDefaultMessage())));
		}
		if (!errors.isEmpty()) {
			problems.setErrors(problem, errors);
		}
		return super.handleExceptionInternal(ex, problem, headers, status, request);
	}

	@Override
	protected ResponseEntity<Object> handleHandlerMethodValidationException(HandlerMethodValidationException ex,
			HttpHeaders headers, HttpStatusCode status, WebRequest request) {
		ProblemDetail problem = problems.create(HttpStatus.BAD_REQUEST, VALIDATION_ERROR, "Validation failed", request);
		List<FieldErrorDetail> errors = new ArrayList<>();
		ex.getParameterValidationResults().forEach(result -> {
			String field = result.getMethodParameter().getParameterName();
			String resolvedField = field == null ? "request" : field;
			for (MessageSourceResolvable error : result.getResolvableErrors()) {
				errors.add(new FieldErrorDetail(resolvedField, message(error.getDefaultMessage())));
			}
		});
		for (MessageSourceResolvable error : ex.getCrossParameterValidationResults()) {
			errors.add(new FieldErrorDetail("request", message(error.getDefaultMessage())));
		}
		if (!errors.isEmpty()) {
			problems.setErrors(problem, errors);
		}
		return super.handleExceptionInternal(ex, problem, headers, status, request);
	}

	@Override
	protected ResponseEntity<Object> handleTypeMismatch(org.springframework.beans.TypeMismatchException ex,
			HttpHeaders headers, HttpStatusCode status, WebRequest request) {
		String field = ex instanceof MethodArgumentTypeMismatchException mismatch ? mismatch.getName() : "request";
		ProblemDetail problem = problems.create(HttpStatus.BAD_REQUEST, VALIDATION_ERROR, "Invalid parameter", request);
		problems.setErrors(problem, List.of(new FieldErrorDetail(field, "Invalid value")));
		return super.handleExceptionInternal(ex, problem, headers, status, request);
	}

	@Override
	protected ResponseEntity<Object> handleMissingServletRequestParameter(MissingServletRequestParameterException ex,
			HttpHeaders headers, HttpStatusCode status, WebRequest request) {
		ProblemDetail problem = problems.create(HttpStatus.BAD_REQUEST, VALIDATION_ERROR, "Missing parameter", request);
		problems.setErrors(problem, List.of(new FieldErrorDetail(ex.getParameterName(), "Required parameter is missing")));
		return super.handleExceptionInternal(ex, problem, headers, status, request);
	}

	@Override
	protected ResponseEntity<Object> handleHttpMessageNotReadable(
			org.springframework.http.converter.HttpMessageNotReadableException ex, HttpHeaders headers,
			HttpStatusCode status, WebRequest request) {
		ProblemDetail problem = problems.create(HttpStatus.BAD_REQUEST, VALIDATION_ERROR, "Malformed request body",
				request);
		return super.handleExceptionInternal(ex, problem, headers, status, request);
	}

	@Override
	protected ResponseEntity<Object> handleNoResourceFoundException(
			org.springframework.web.servlet.resource.NoResourceFoundException ex, HttpHeaders headers,
			HttpStatusCode status, WebRequest request) {
		ProblemDetail problem = problems.create(HttpStatus.NOT_FOUND, "NOT_FOUND", "Resource not found", request);
		return super.handleExceptionInternal(ex, problem, headers, status, request);
	}

	@Override
	protected ResponseEntity<Object> handleHttpRequestMethodNotSupported(
			org.springframework.web.HttpRequestMethodNotSupportedException ex, HttpHeaders headers,
			HttpStatusCode status, WebRequest request) {
		ProblemDetail problem = problems.create(HttpStatus.METHOD_NOT_ALLOWED, "METHOD_NOT_ALLOWED",
				"Method not allowed", request);
		return super.handleExceptionInternal(ex, problem, headers, status, request);
	}

	@Override
	protected ResponseEntity<Object> handleHttpMediaTypeNotSupported(
			org.springframework.web.HttpMediaTypeNotSupportedException ex, HttpHeaders headers,
			HttpStatusCode status, WebRequest request) {
		ProblemDetail problem = problems.create(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "UNSUPPORTED_MEDIA_TYPE",
				"Unsupported media type", request);
		return super.handleExceptionInternal(ex, problem, headers, status, request);
	}

	@Override
	protected ResponseEntity<Object> handleExceptionInternal(Exception ex, Object body, HttpHeaders headers,
			HttpStatusCode statusCode, WebRequest request) {
		ProblemDetail problem;
		if (body instanceof ProblemDetail detail) {
			problem = detail;
		} else {
			HttpStatus status = HttpStatus.resolve(statusCode.value());
			problem = problems.create(status == null ? HttpStatus.INTERNAL_SERVER_ERROR : status,
					codeFor(statusCode), "Request failed", request);
		}
		problem.setType(java.net.URI.create("about:blank"));
		problem.setInstance(problems.instance(request));
		if (problem.getProperties() == null || !problem.getProperties().containsKey("code")) {
			problem.setProperty("code", codeFor(statusCode));
		}
		return super.handleExceptionInternal(ex, problem, headers, statusCode, request);
	}

	@ExceptionHandler(InvalidCredentialsException.class)
	ResponseEntity<Object> handleInvalidCredentials(InvalidCredentialsException ex, WebRequest request) {
		return response(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", "Invalid credentials", request);
	}

	@ExceptionHandler(RefreshTokenReusedException.class)
	ResponseEntity<Object> handleRefreshTokenReused(RefreshTokenReusedException ex, WebRequest request) {
		return response(HttpStatus.UNAUTHORIZED, "REFRESH_TOKEN_REUSED", "Refresh token was reused", request);
	}

	@ExceptionHandler(RefreshTokenInvalidException.class)
	ResponseEntity<Object> handleRefreshTokenInvalid(RefreshTokenInvalidException ex, WebRequest request) {
		return response(HttpStatus.UNAUTHORIZED, "REFRESH_TOKEN_INVALID", "Refresh token is invalid", request);
	}

	@ExceptionHandler(UserNotFoundException.class)
	ResponseEntity<Object> handleUserNotFound(UserNotFoundException ex, WebRequest request) {
		return response(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "User not found", request);
	}

	@ExceptionHandler(UserEmailTakenException.class)
	ResponseEntity<Object> handleUserEmailTaken(UserEmailTakenException ex, WebRequest request) {
		return response(HttpStatus.CONFLICT, "USER_EMAIL_TAKEN", "Email is already registered", request);
	}

	@ExceptionHandler(UserVersionConflictException.class)
	ResponseEntity<Object> handleUserVersionConflict(UserVersionConflictException ex, WebRequest request) {
		return response(HttpStatus.CONFLICT, "USER_VERSION_CONFLICT", "User version conflict", request);
	}

	@ExceptionHandler(UserConflictException.class)
	ResponseEntity<Object> handleUserConflict(UserConflictException ex, WebRequest request) {
		return response(HttpStatus.CONFLICT, "USER_CONFLICT", "User conflicts with existing data", request);
	}

	@ExceptionHandler(LastAdminProtectedException.class)
	ResponseEntity<Object> handleLastAdminProtected(LastAdminProtectedException ex, WebRequest request) {
		return response(HttpStatus.CONFLICT, "LAST_ADMIN_PROTECTED",
				"At least one active administrator is required", request);
	}

	@ExceptionHandler(InvalidRoleException.class)
	ResponseEntity<Object> handleInvalidRole(InvalidRoleException ex, WebRequest request) {
		ProblemDetail problem = problems.create(HttpStatus.BAD_REQUEST, VALIDATION_ERROR, "Validation failed", request);
		problems.setErrors(problem, List.of(new FieldErrorDetail(ex.getField(), "Invalid role")));
		return response(HttpStatus.BAD_REQUEST, problem);
	}

	@ExceptionHandler(CategoryNotFoundException.class)
	ResponseEntity<Object> handleCategoryNotFound(CategoryNotFoundException ex, WebRequest request) {
		return response(HttpStatus.NOT_FOUND, "CATEGORY_NOT_FOUND", ex.getMessage(), request);
	}

	@ExceptionHandler(CategoryNameTakenException.class)
	ResponseEntity<Object> handleCategoryNameTaken(CategoryNameTakenException ex, WebRequest request) {
		return response(HttpStatus.CONFLICT, "CATEGORY_NAME_TAKEN", ex.getMessage(), request);
	}

	@ExceptionHandler(CategorySlugTakenException.class)
	ResponseEntity<Object> handleCategorySlugTaken(CategorySlugTakenException ex, WebRequest request) {
		return response(HttpStatus.CONFLICT, "CATEGORY_SLUG_TAKEN", ex.getMessage(), request);
	}

	@ExceptionHandler(CategoryVersionConflictException.class)
	ResponseEntity<Object> handleCategoryVersionConflict(CategoryVersionConflictException ex, WebRequest request) {
		return response(HttpStatus.CONFLICT, "CATEGORY_VERSION_CONFLICT", ex.getMessage(), request);
	}

	@ExceptionHandler(DishNotFoundException.class)
	ResponseEntity<Object> handleDishNotFound(DishNotFoundException ex, WebRequest request) {
		return response(HttpStatus.NOT_FOUND, "DISH_NOT_FOUND", ex.getMessage(), request);
	}

	@ExceptionHandler(DishVersionConflictException.class)
	ResponseEntity<Object> handleDishVersionConflict(DishVersionConflictException ex, WebRequest request) {
		return response(HttpStatus.CONFLICT, "DISH_VERSION_CONFLICT", ex.getMessage(), request);
	}

	@ExceptionHandler(DishConflictException.class)
	ResponseEntity<Object> handleDishConflict(DishConflictException ex, WebRequest request) {
		return response(HttpStatus.CONFLICT, "DISH_CONFLICT", ex.getMessage(), request);
	}

	@ExceptionHandler(InvalidDishCategoryException.class)
	ResponseEntity<Object> handleInvalidDishCategory(InvalidDishCategoryException ex, WebRequest request) {
		ProblemDetail problem = problems.create(HttpStatus.BAD_REQUEST, VALIDATION_ERROR, "Validation failed", request);
		problems.setErrors(problem, List.of(new FieldErrorDetail(ex.getField(), "Category does not exist")));
		return response(HttpStatus.BAD_REQUEST, problem);
	}

	@ExceptionHandler(OrderNotFoundException.class)
	ResponseEntity<Object> handleOrderNotFound(OrderNotFoundException ex, WebRequest request) {
		return response(HttpStatus.NOT_FOUND, "ORDER_NOT_FOUND", "Order does not exist", request);
	}

	@ExceptionHandler(OrderAlreadyOpenException.class)
	ResponseEntity<Object> handleOrderAlreadyOpen(OrderAlreadyOpenException ex, WebRequest request) {
		return response(HttpStatus.CONFLICT, "ORDER_ALREADY_OPEN", "The table already has an open order", request);
	}

	@ExceptionHandler(OrderItemNotFoundException.class)
	ResponseEntity<Object> handleOrderItemNotFound(OrderItemNotFoundException ex, WebRequest request) {
		return response(HttpStatus.NOT_FOUND, "ITEM_NOT_FOUND", "Order item does not exist", request);
	}

	@ExceptionHandler(OrderTransitionException.class)
	ResponseEntity<Object> handleOrderTransition(OrderTransitionException ex, WebRequest request) {
		return response(HttpStatus.CONFLICT, "INVALID_STATE_TRANSITION", ex.getMessage(), request);
	}

	@ExceptionHandler(OrderInvalidRequestException.class)
	ResponseEntity<Object> handleOrderInvalidRequest(OrderInvalidRequestException ex, WebRequest request) {
		ProblemDetail problem = problems.create(HttpStatus.BAD_REQUEST, VALIDATION_ERROR, "Validation failed", request);
		problems.setErrors(problem, List.of(new FieldErrorDetail(ex.getField(), ex.getMessage())));
		return response(HttpStatus.BAD_REQUEST, problem);
	}

	@ExceptionHandler(ReportInvalidRequestException.class)
	ResponseEntity<Object> handleReportInvalidRequest(ReportInvalidRequestException ex, WebRequest request) {
		ProblemDetail problem = problems.create(HttpStatus.BAD_REQUEST, VALIDATION_ERROR, "Validation failed", request);
		problems.setErrors(problem, List.of(new FieldErrorDetail(ex.getField(), ex.getMessage())));
		return response(HttpStatus.BAD_REQUEST, problem);
	}

	@ExceptionHandler(TableNotFoundException.class)
	ResponseEntity<Object> handleTableNotFound(TableNotFoundException ex, WebRequest request) {
		return response(HttpStatus.NOT_FOUND, "TABLE_NOT_FOUND", "Table does not exist", request);
	}

	@ExceptionHandler(TableCodeTakenException.class)
	ResponseEntity<Object> handleTableCodeTaken(TableCodeTakenException ex, WebRequest request) {
		return response(HttpStatus.CONFLICT, "TABLE_CODE_TAKEN", "Table code is already in use", request);
	}

	@ExceptionHandler(TableVersionConflictException.class)
	ResponseEntity<Object> handleTableVersionConflict(TableVersionConflictException ex, WebRequest request) {
		return response(HttpStatus.CONFLICT, "TABLE_VERSION_CONFLICT", "The table was modified concurrently", request);
	}

	@ExceptionHandler(TableOccupiedException.class)
	ResponseEntity<Object> handleTableOccupied(TableOccupiedException ex, WebRequest request) {
		return response(HttpStatus.CONFLICT, "TABLE_OCCUPIED", "Table is not available", request);
	}

	@ExceptionHandler(OccupancyNotFoundException.class)
	ResponseEntity<Object> handleOccupancyNotFound(OccupancyNotFoundException ex, WebRequest request) {
		return response(HttpStatus.NOT_FOUND, "OCCUPANCY_NOT_FOUND", "Occupancy does not exist or is not active",
				request);
	}

	@ExceptionHandler(OpeningHoursNotFoundException.class)
	ResponseEntity<Object> handleOpeningHoursNotFound(OpeningHoursNotFoundException ex, WebRequest request) {
		return response(HttpStatus.NOT_FOUND, "OPENING_HOURS_NOT_FOUND", "Operating-hour window does not exist",
				request);
	}

	@ExceptionHandler(OpeningHoursConflictException.class)
	ResponseEntity<Object> handleOpeningHoursConflict(OpeningHoursConflictException ex, WebRequest request) {
		return response(HttpStatus.CONFLICT, "OPENING_HOURS_CONFLICT",
				"Operating-hour window conflicts with an existing one", request);
	}

	@ExceptionHandler(com.luis_jsx.bistro_360.dining.application.OpeningHoursInvalidWindowException.class)
	ResponseEntity<Object> handleOpeningHoursInvalidWindow(
			com.luis_jsx.bistro_360.dining.application.OpeningHoursInvalidWindowException ex, WebRequest request) {
		ProblemDetail problem = problems.create(HttpStatus.BAD_REQUEST, VALIDATION_ERROR, "Validation failed", request);
		problems.setErrors(problem, List.of(new FieldErrorDetail(ex.getField(), ex.getMessage())));
		return response(HttpStatus.BAD_REQUEST, problem);
	}

	@ExceptionHandler(ReservationNotFoundException.class)
	ResponseEntity<Object> handleReservationNotFound(ReservationNotFoundException ex, WebRequest request) {
		return response(HttpStatus.NOT_FOUND, "RESERVATION_NOT_FOUND", "Reservation does not exist", request);
	}

	@ExceptionHandler(ReservationVersionConflictException.class)
	ResponseEntity<Object> handleReservationVersionConflict(ReservationVersionConflictException ex,
			WebRequest request) {
		return response(HttpStatus.CONFLICT, "RESERVATION_VERSION_CONFLICT",
				"The reservation was modified concurrently", request);
	}

	@ExceptionHandler(SlotTakenException.class)
	ResponseEntity<Object> handleSlotTaken(SlotTakenException ex, WebRequest request) {
		return response(HttpStatus.CONFLICT, "SLOT_TAKEN", "The slot is no longer available", request);
	}

	@ExceptionHandler(ReservationTransitionException.class)
	ResponseEntity<Object> handleReservationTransition(ReservationTransitionException ex, WebRequest request) {
		return response(HttpStatus.CONFLICT, "INVALID_STATE_TRANSITION", ex.getMessage(), request);
	}

	@ExceptionHandler(IdempotencyInProgressException.class)
	ResponseEntity<Object> handleIdempotencyInProgress(IdempotencyInProgressException ex, WebRequest request) {
		return response(HttpStatus.CONFLICT, "IDEMPOTENCY_IN_PROGRESS",
				"An identical request is still being processed", request);
	}

	@ExceptionHandler(IdempotencyKeyReuseException.class)
	ResponseEntity<Object> handleIdempotencyKeyReuse(IdempotencyKeyReuseException ex, WebRequest request) {
		return response(HttpStatus.CONFLICT, "IDEMPOTENCY_KEY_REUSED",
				"Idempotency key was already used with a different payload", request);
	}

	@ExceptionHandler(HoldExpiredException.class)
	ResponseEntity<Object> handleHoldExpired(HoldExpiredException ex, WebRequest request) {
		return response(HttpStatus.GONE, "HOLD_EXPIRED", "The hold on this reservation expired", request);
	}

	@ExceptionHandler(OutOfOperatingHoursException.class)
	ResponseEntity<Object> handleOutOfOperatingHours(OutOfOperatingHoursException ex, WebRequest request) {
		return response(HttpStatus.UNPROCESSABLE_ENTITY, "OUT_OF_OPERATING_HOURS",
				"The requested time is outside operating hours", request);
	}

	@ExceptionHandler(CustomerNotFoundException.class)
	ResponseEntity<Object> handleCustomerNotFound(CustomerNotFoundException ex, WebRequest request) {
		return response(HttpStatus.NOT_FOUND, "CUSTOMER_NOT_FOUND", "Customer does not exist", request);
	}

	@ExceptionHandler(BusinessRuleViolationException.class)
	ResponseEntity<Object> handleBusinessRuleViolation(BusinessRuleViolationException ex, WebRequest request) {
		return response(HttpStatus.UNPROCESSABLE_ENTITY, "BUSINESS_RULE_VIOLATION", ex.getMessage(), request);
	}

	@ExceptionHandler(MissingIdempotencyKeyException.class)
	ResponseEntity<Object> handleMissingIdempotencyKey(MissingIdempotencyKeyException ex, WebRequest request) {
		ProblemDetail problem = problems.create(HttpStatus.BAD_REQUEST, VALIDATION_ERROR, "Validation failed",
				request);
		problems.setErrors(problem,
				List.of(new FieldErrorDetail("Idempotency-Key", "Idempotency-Key header is required")));
		return response(HttpStatus.BAD_REQUEST, problem);
	}

	@ExceptionHandler(InvalidCustomerContactException.class)
	ResponseEntity<Object> handleInvalidCustomerContact(InvalidCustomerContactException ex, WebRequest request) {
		ProblemDetail problem = problems.create(HttpStatus.BAD_REQUEST, VALIDATION_ERROR, "Validation failed",
				request);
		problems.setErrors(problem, List.of(
				new FieldErrorDetail("email", "Email or phone is required"),
				new FieldErrorDetail("phone", "Email or phone is required")));
		return response(HttpStatus.BAD_REQUEST, problem);
	}

	@ExceptionHandler(InvalidContactException.class)
	ResponseEntity<Object> handleInvalidContact(InvalidContactException ex, WebRequest request) {
		ProblemDetail problem = problems.create(HttpStatus.BAD_REQUEST, VALIDATION_ERROR, "Validation failed",
				request);
		problems.setErrors(problem,
				List.of(new FieldErrorDetail(ex.getField(), "Invalid phone format")));
		return response(HttpStatus.BAD_REQUEST, problem);
	}

	@ExceptionHandler(SettingsNotFoundException.class)
	ResponseEntity<Object> handleSettingsNotFound(SettingsNotFoundException ex, WebRequest request) {
		return response(HttpStatus.NOT_FOUND, "SETTINGS_NOT_FOUND", ex.getMessage(), request);
	}

	@ExceptionHandler(SettingsVersionConflictException.class)
	ResponseEntity<Object> handleSettingsVersionConflict(SettingsVersionConflictException ex, WebRequest request) {
		return response(HttpStatus.CONFLICT, "SETTINGS_VERSION_CONFLICT", ex.getMessage(), request);
	}

	@ExceptionHandler(SettingsConflictException.class)
	ResponseEntity<Object> handleSettingsConflict(SettingsConflictException ex, WebRequest request) {
		return response(HttpStatus.CONFLICT, "SETTINGS_CONFLICT", ex.getMessage(), request);
	}

	@ExceptionHandler(InvalidSortException.class)
	ResponseEntity<Object> handleInvalidSort(InvalidSortException ex, WebRequest request) {
		ProblemDetail problem = problems.create(HttpStatus.BAD_REQUEST, "INVALID_SORT", "Invalid sort parameter",
				request);
		problems.setErrors(problem, List.of(new FieldErrorDetail("sort", "Invalid sort parameter")));
		return response(HttpStatus.BAD_REQUEST, problem);
	}

	@ExceptionHandler(InvalidPageSizeException.class)
	ResponseEntity<Object> handleInvalidPageSize(InvalidPageSizeException ex, WebRequest request) {
		ProblemDetail problem = problems.create(HttpStatus.BAD_REQUEST, VALIDATION_ERROR, "Invalid page size", request);
		problems.setErrors(problem,
				List.of(new FieldErrorDetail("size", "Page size must be between 1 and 100")));
		return response(HttpStatus.BAD_REQUEST, problem);
	}

	@ExceptionHandler(DataIntegrityViolationException.class)
	ResponseEntity<Object> handleDataIntegrityViolation(DataIntegrityViolationException ex, WebRequest request) {
		if (isDuplicateKey(ex)) {
			return response(HttpStatus.CONFLICT, "CATEGORY_CONFLICT", "Category conflicts with existing data",
					request);
		}
		log.error("Unexpected data integrity violation", ex);
		return response(HttpStatus.INTERNAL_SERVER_ERROR, INTERNAL_ERROR, "Unexpected error", request);
	}

	@ExceptionHandler(AuthenticationException.class)
	ResponseEntity<Object> handleAuthentication(AuthenticationException ex, WebRequest request) {
		return response(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "Authentication required", request);
	}

	@ExceptionHandler(AccessDeniedException.class)
	ResponseEntity<Object> handleAccessDenied(AccessDeniedException ex, WebRequest request) {
		return response(HttpStatus.FORBIDDEN, "FORBIDDEN", "Access denied", request);
	}

	@ExceptionHandler(ConstraintViolationException.class)
	ResponseEntity<Object> handleConstraintViolation(ConstraintViolationException ex, WebRequest request) {
		ProblemDetail problem = problems.create(HttpStatus.BAD_REQUEST, VALIDATION_ERROR, "Validation failed", request);
		List<FieldErrorDetail> errors = new ArrayList<>();
		for (ConstraintViolation<?> violation : ex.getConstraintViolations()) {
			errors.add(new FieldErrorDetail(violation.getPropertyPath().toString(), message(violation.getMessage())));
		}
		if (!errors.isEmpty()) {
			problems.setErrors(problem, errors);
		}
		return response(HttpStatus.BAD_REQUEST, problem);
	}

	@ExceptionHandler(Exception.class)
	ResponseEntity<Object> handleUnexpected(Exception ex, WebRequest request) {
		log.error("Unexpected error", ex);
		return response(HttpStatus.INTERNAL_SERVER_ERROR, INTERNAL_ERROR, "Unexpected error", request);
	}

	private ResponseEntity<Object> response(HttpStatus status, String code, String detail, WebRequest request) {
		return response(status, problems.create(status, code, detail, request));
	}

	private ResponseEntity<Object> response(HttpStatus status, ProblemDetail problem) {
		return ResponseEntity.status(status)
				.contentType(org.springframework.http.MediaType.APPLICATION_PROBLEM_JSON)
				.body(problem);
	}

	private static String message(String value) {
		return value == null || value.isBlank() ? "Invalid value" : value;
	}

	private static String codeFor(HttpStatusCode status) {
		return switch (status.value()) {
			case 400 -> VALIDATION_ERROR;
			case 404 -> "NOT_FOUND";
			case 405 -> "METHOD_NOT_ALLOWED";
			case 415 -> "UNSUPPORTED_MEDIA_TYPE";
			default -> INTERNAL_ERROR;
		};
	}

	private static boolean isDuplicateKey(DataIntegrityViolationException ex) {
		Throwable cause = ex.getMostSpecificCause();
		while (cause != null) {
			if (cause instanceof SQLException sql
					&& "23000".equals(sql.getSQLState())
					&& sql.getErrorCode() == 1062) {
				return true;
			}
			cause = cause.getCause();
		}
		return false;
	}
}
