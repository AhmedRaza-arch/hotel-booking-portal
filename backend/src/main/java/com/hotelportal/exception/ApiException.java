package com.hotelportal.exception;

import com.hotelportal.dto.ApiError.FieldIssue;
import java.util.List;
import org.springframework.http.HttpStatus;

/** Business-rule failure carrying the HTTP status and a stable machine-readable code. */
public class ApiException extends RuntimeException {

    private final HttpStatus status;
    private final String code;
    private final List<FieldIssue> fieldErrors;

    public ApiException(HttpStatus status, String code, String message, List<FieldIssue> fieldErrors) {
        super(message);
        this.status = status;
        this.code = code;
        this.fieldErrors = fieldErrors;
    }

    public static ApiException validation(String field, String message) {
        return new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", message,
                List.of(new FieldIssue(field, message)));
    }

    public static ApiException notFound(String message) {
        return new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", message, List.of());
    }

    public static ApiException conflict(String code, String message) {
        return new ApiException(HttpStatus.CONFLICT, code, message, List.of());
    }

    public HttpStatus getStatus() { return status; }
    public String getCode() { return code; }
    public List<FieldIssue> getFieldErrors() { return fieldErrors; }
}
