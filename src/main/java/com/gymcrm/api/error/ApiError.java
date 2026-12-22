package com.gymcrm.api.error;

import com.gymcrm.api.logging.TransactionIdFilter;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;

import java.time.Instant;
import java.util.List;

public record ApiError(
        Instant timestamp,
        int status,
        String error,
        String message,
        String path,
        String transactionId,
        List<String> details) {

    public static ApiError of(HttpStatusCode status, String message, String path, List<String> details) {
        HttpStatus resolved = HttpStatus.resolve(status.value());
        String reason = resolved == null ? "Error" : resolved.getReasonPhrase();
        return new ApiError(Instant.now(), status.value(), reason, message, path,
                TransactionIdFilter.currentTransactionId(), details);
    }
}
