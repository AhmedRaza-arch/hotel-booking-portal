package com.hotelportal.dto;

import java.time.Instant;
import java.util.List;

/** Consistent error body returned by every failing API call. */
public record ApiError(Instant timestamp, int status, String error, String code, String message, String path,
                       List<FieldIssue> fieldErrors) {

    public record FieldIssue(String field, String message) {
    }
}
