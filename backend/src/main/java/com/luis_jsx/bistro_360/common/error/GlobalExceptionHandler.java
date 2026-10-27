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
import com.luis_jsx.bistro_360.menu.application.CategoryNameTakenException;
import com.luis_jsx.bistro_360.menu.application.CategoryNotFoundException;
import com.luis_jsx.bistro_360.menu.application.CategorySlugTakenException;
import com.luis_jsx.bistro_360.menu.application.CategoryVersionConflictException;
import com.luis_jsx.bistro_360.menu.application.DishConflictException;
import com.luis_jsx.bistro_360.menu.application.DishNotFoundException;
import com.luis_jsx.bistro_360.menu.application.DishVersionConflictException;
import com.luis_jsx.bistro_360.menu.application.InvalidDishCategoryException;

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
