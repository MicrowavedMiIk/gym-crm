package com.gymcrm.api.security;

import com.gymcrm.dto.Credentials;
import com.gymcrm.exception.AuthenticationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

public class BasicCredentialsArgumentResolver implements HandlerMethodArgumentResolver {

    private static final Logger log = LoggerFactory.getLogger(BasicCredentialsArgumentResolver.class);
    private static final String PREFIX = "Basic ";

    @Override
    public boolean supportsParameter(MethodParameter parameter) {
        return Credentials.class.equals(parameter.getParameterType());
    }

    @Override
    public Object resolveArgument(MethodParameter parameter, ModelAndViewContainer mavContainer,
                                  NativeWebRequest webRequest, WebDataBinderFactory binderFactory) {
        String header = webRequest.getHeader(HttpHeaders.AUTHORIZATION);
        if (header == null || !header.regionMatches(true, 0, PREFIX, 0, PREFIX.length())) {
            log.warn("Request has no Basic authorization header");
            throw new AuthenticationException("Basic authentication credentials are required");
        }
        String decoded = decode(header.substring(PREFIX.length()).trim());
        int separator = decoded.indexOf(':');
        if (separator <= 0 || separator == decoded.length() - 1) {
            log.warn("Basic authorization header has no username or no password");
            throw new AuthenticationException("Basic authentication credentials are malformed");
        }
        return new Credentials(decoded.substring(0, separator), decoded.substring(separator + 1));
    }

    private static String decode(String encoded) {
        try {
            return new String(Base64.getDecoder().decode(encoded), StandardCharsets.UTF_8);
        } catch (IllegalArgumentException e) {
            log.warn("Basic authorization header is not valid Base64");
            throw new AuthenticationException("Basic authentication credentials are malformed");
        }
    }
}
