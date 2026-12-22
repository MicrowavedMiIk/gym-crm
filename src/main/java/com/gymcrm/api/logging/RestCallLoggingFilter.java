package com.gymcrm.api.logging;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.ContentCachingRequestWrapper;
import org.springframework.web.util.ContentCachingResponseWrapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
public class RestCallLoggingFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(RestCallLoggingFilter.class);
    private static final int MAX_LOGGED_CHARACTERS = 1000;

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI();
        return path.startsWith("/swagger-ui") || path.startsWith("/v3/api-docs");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        ContentCachingRequestWrapper wrappedRequest = new ContentCachingRequestWrapper(request);
        ContentCachingResponseWrapper wrappedResponse = new ContentCachingResponseWrapper(response);
        long started = System.nanoTime();
        try {
            chain.doFilter(wrappedRequest, wrappedResponse);
        } finally {
            logCall(wrappedRequest, wrappedResponse, started);
            wrappedResponse.copyBodyToResponse();
        }
    }

    private void logCall(ContentCachingRequestWrapper request, ContentCachingResponseWrapper response,
                         long started) {
        String query = request.getQueryString();
        String target = query == null ? request.getRequestURI() : request.getRequestURI() + "?" + query;
        String requestBody = SensitiveDataMasker.maskAndTruncate(
                new String(request.getContentAsByteArray(), StandardCharsets.UTF_8), MAX_LOGGED_CHARACTERS);
        String responseBody = SensitiveDataMasker.maskAndTruncate(
                new String(response.getContentAsByteArray(), StandardCharsets.UTF_8), MAX_LOGGED_CHARACTERS);
        int status = response.getStatus();
        long millis = (System.nanoTime() - started) / 1_000_000;
        String format = "REST call {} {} request=[{}] -> status={} response=[{}] ({} ms)";
        if (status >= 500) {
            log.error(format, request.getMethod(), target, requestBody, status, responseBody, millis);
        } else if (status >= 400) {
            log.warn(format, request.getMethod(), target, requestBody, status, responseBody, millis);
        } else {
            log.info(format, request.getMethod(), target, requestBody, status, responseBody, millis);
        }
    }
}
