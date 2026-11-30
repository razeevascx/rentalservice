package com.onlinerental.dto;

import java.time.Instant;
/**
 * Stable error response without SQL or stack traces.
 *
 * @param timestamp occurrence time
 * @param status HTTP status
 * @param error status description
 * @param message safe details
 * @param path request path
 */
public record ApiError(Instant timestamp, int status, String error, String message, String path) {}
