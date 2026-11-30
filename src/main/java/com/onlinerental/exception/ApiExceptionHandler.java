package com.onlinerental.exception;

import com.onlinerental.dto.ApiError;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.*;
import org.springframework.dao.*;
import org.springframework.http.*;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpMediaTypeNotAcceptableException;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import java.time.Instant;
/** Converts failures into safe, consistent JSON errors. */
@RestControllerAdvice
public class ApiExceptionHandler {
    /** Creates the shared MVC advice used to format API errors. */
    public ApiExceptionHandler() { }

    private static final Logger LOG = LoggerFactory.getLogger(ApiExceptionHandler.class);
    /**
     * Handles absent resources.
     *
     * @param ex failure
     * @param request HTTP request
     * @return error
     */
    @ExceptionHandler(RecordNotFoundException.class)
    public ResponseEntity<ApiError> notFound(RecordNotFoundException ex, HttpServletRequest request) {
        return error(HttpStatus.NOT_FOUND, ex.getMessage(), request);
    }
    /**
     * Handles requests without a matching API route.
     *
     * @param ex routing failure
     * @param request HTTP request
     * @return safe not-found error
     */
    @ExceptionHandler({NoHandlerFoundException.class, NoResourceFoundException.class})
    public ResponseEntity<ApiError> unknownRoute(Exception ex, HttpServletRequest request) {
        return error(HttpStatus.NOT_FOUND, "Endpoint not found", request);
    }
    /**
     * Handles state conflicts.
     *
     * @param ex failure
     * @param request HTTP request
     * @return error
     */
    @ExceptionHandler({ItemAlreadyRentedException.class, RentalNotActiveException.class, DataIntegrityViolationException.class, ConcurrencyFailureException.class})
    public ResponseEntity<ApiError> conflict(Exception ex, HttpServletRequest request) {
        String message = ex instanceof DataAccessException ? "Operation conflicts with existing data or rental history" : ex.getMessage();
        LOG.info("Conflict at {} ({})", request.getRequestURI(), ex.getClass().getSimpleName());
        return error(HttpStatus.CONFLICT, message, request);
    }
    /**
     * Handles invalid input without echoing submitted values.
     *
     * @param ex failure
     * @param request HTTP request
     * @return error
     */
    @ExceptionHandler({InvalidRentalRequestException.class, IllegalArgumentException.class, HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class})
    public ResponseEntity<ApiError> badRequest(Exception ex, HttpServletRequest request) {
        return error(HttpStatus.BAD_REQUEST, ex instanceof InvalidRentalRequestException ? ex.getMessage() : "Invalid request values or JSON", request);
    }
    /**
     * Handles bean validation.
     *
     * @param ex validation failure
     * @param request HTTP request
     * @return error
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> validation(MethodArgumentNotValidException ex, HttpServletRequest request) {
        String message = ex.getBindingResult().getFieldErrors().stream().map(e -> e.getField()+": "+e.getDefaultMessage()).sorted().distinct().reduce((a, b) -> a+"; "+b).orElse("Invalid request");
        return error(HttpStatus.BAD_REQUEST, message, request);
    }
    /**
     * Handles unsupported verbs.
     *
     * @param ex failure
     * @param request HTTP request
     * @return error
     */
    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ApiError> method(HttpRequestMethodNotSupportedException ex, HttpServletRequest request) {
        return error(HttpStatus.METHOD_NOT_ALLOWED, "Method not allowed", request);
    }
    /**
     * Handles unsupported content types.
     *
     * @param ex failure
     * @param request HTTP request
     * @return error
     */
    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<ApiError> media(HttpMediaTypeNotSupportedException ex, HttpServletRequest request) {
        return error(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Use application/json", request);
    }
    /**
     * Handles clients requesting an unsupported response format.
     *
     * @param ex negotiation failure
     * @param request HTTP request
     * @return not-acceptable status
     */
    @ExceptionHandler(HttpMediaTypeNotAcceptableException.class)
    public ResponseEntity<ApiError> notAcceptable(HttpMediaTypeNotAcceptableException ex, HttpServletRequest request) {
        return error(HttpStatus.NOT_ACCEPTABLE, "Use Accept: application/json", request);
    }
    /**
     * Handles unexpected failures without exposing internals.
     *
     * @param ex failure
     * @param request HTTP request
     * @return error
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiError> unexpected(Exception ex, HttpServletRequest request) {
        LOG.error("Unexpected request failure at {} ({})", request.getRequestURI(), ex.getClass().getSimpleName());
        return error(HttpStatus.INTERNAL_SERVER_ERROR, "An unexpected error occurred", request);
    }
    private ResponseEntity<ApiError> error(HttpStatus status, String message, HttpServletRequest request) {
        return ResponseEntity.status(status).body(new ApiError(Instant.now(), status.value(), status.getReasonPhrase(), message, request.getRequestURI()));
    }
}
