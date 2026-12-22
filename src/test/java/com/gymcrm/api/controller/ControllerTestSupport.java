package com.gymcrm.api.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.gymcrm.api.error.GlobalExceptionHandler;
import com.gymcrm.api.logging.RestCallLoggingFilter;
import com.gymcrm.api.logging.TransactionIdFilter;
import com.gymcrm.api.security.BasicCredentialsArgumentResolver;
import com.gymcrm.facade.GymFacade;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

import static org.mockito.Mockito.mock;

abstract class ControllerTestSupport {

    static final ObjectMapper MAPPER = JsonMapper.builder()
            .findAndAddModules()
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
            .build();

    protected final GymFacade gym = mock(GymFacade.class);
    protected MockMvc mvc;

    protected void init(Object controller) {
        mvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .setCustomArgumentResolvers(new BasicCredentialsArgumentResolver())
                .setMessageConverters(new MappingJackson2HttpMessageConverter(MAPPER))
                .addFilters(new TransactionIdFilter(), new RestCallLoggingFilter())
                .build();
    }

    static String basic(String username, String password) {
        String raw = username + ":" + password;
        return "Basic " + Base64.getEncoder().encodeToString(raw.getBytes(StandardCharsets.UTF_8));
    }
}
