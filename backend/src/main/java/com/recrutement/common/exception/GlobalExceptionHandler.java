package com.recrutement.common.exception;

import java.time.Instant;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {

	@ExceptionHandler(NotFoundException.class)
	ResponseEntity<ApiError> notFound(NotFoundException ex) {
		return build(HttpStatus.NOT_FOUND, "NOT_FOUND", ex.getMessage(), List.of());
	}

	private static ResponseEntity<ApiError> build(
			HttpStatus status, String code, String message, List<String> details) {
		return ResponseEntity.status(status)
				.body(new ApiError(Instant.now(), status.value(), code, message, details));
	}

}