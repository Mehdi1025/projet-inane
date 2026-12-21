package com.recrutement.common.exception;

import java.time.Instant;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {

	@ExceptionHandler(NotFoundException.class)
	ResponseEntity<ApiError> notFound(NotFoundException ex) {
		return build(HttpStatus.NOT_FOUND, "NOT_FOUND", ex.getMessage(), List.of());
	}

	@ExceptionHandler(ConflictException.class)
	ResponseEntity<ApiError> conflict(ConflictException ex) {
		return build(HttpStatus.CONFLICT, "CONFLICT", ex.getMessage(), List.of());
	}

	@ExceptionHandler(ForbiddenActionException.class)
	ResponseEntity<ApiError> forbiddenAction(ForbiddenActionException ex) {
		return build(HttpStatus.FORBIDDEN, "FORBIDDEN", ex.getMessage(), List.of());
	}

	@ExceptionHandler(AccessDeniedException.class)
	ResponseEntity<ApiError> accessDenied(AccessDeniedException ex) {
		return build(HttpStatus.FORBIDDEN, "FORBIDDEN", "Accès refusé.", List.of());
	}

	@ExceptionHandler(BadCredentialsException.class)
	ResponseEntity<ApiError> badCredentials(BadCredentialsException ex) {
		return build(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", ex.getMessage(), List.of());
	}

	@ExceptionHandler(MethodArgumentNotValidException.class)
	ResponseEntity<ApiError> validation(MethodArgumentNotValidException ex) {
		List<String> details = ex.getBindingResult().getFieldErrors().stream()
				.map(GlobalExceptionHandler::formaterErreurChamp)
				.toList();
		return build(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "Données invalides.", details);
	}

	private static String formaterErreurChamp(FieldError erreur) {
		return erreur.getField() + ": " + erreur.getDefaultMessage();
	}

	private static ResponseEntity<ApiError> build(
			HttpStatus status, String code, String message, List<String> details) {
		return ResponseEntity.status(status)
				.body(new ApiError(Instant.now(), status.value(), code, message, details));
	}

}