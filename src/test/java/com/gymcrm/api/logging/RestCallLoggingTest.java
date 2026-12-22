package com.gymcrm.api.logging;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.gymcrm.api.controller.TraineeController;
import com.gymcrm.api.error.GlobalExceptionHandler;
import com.gymcrm.api.security.BasicCredentialsArgumentResolver;
import com.gymcrm.dto.Credentials;
import com.gymcrm.facade.GymFacade;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

class RestCallLoggingTest {

    private final ListAppender<ILoggingEvent> appender = new ListAppender<>();
    private final Logger callLogger = (Logger) LoggerFactory.getLogger(RestCallLoggingFilter.class);
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        GymFacade gym = mock(GymFacade.class);
        when(gym.createTrainee("Nino", "Beridze", null, null)).thenReturn(new Credentials("Nino.Beridze", "TopSecret99"));
        mvc = MockMvcBuilders.standaloneSetup(new TraineeController(gym))
                .setControllerAdvice(new GlobalExceptionHandler())
                .setCustomArgumentResolvers(new BasicCredentialsArgumentResolver())
                .setMessageConverters(new MappingJackson2HttpMessageConverter(JsonMapper.builder().findAndAddModules().build()))
                .addFilters(new TransactionIdFilter(), new RestCallLoggingFilter())
                .build();
        appender.start();
        callLogger.addAppender(appender);
    }

    @AfterEach
    void tearDown() {
        callLogger.detachAppender(appender);
    }

    @Test
    void everyCallIsLoggedWithMethodEndpointStatusAndMaskedBodies() throws Exception {
        String transactionId = mvc.perform(post("/api/v1/trainees").contentType(APPLICATION_JSON)
                        .content("{\"firstName\":\"Nino\",\"lastName\":\"Beridze\"}"))
                .andReturn().getResponse().getHeader("X-Transaction-Id");

        assertEquals(1, appender.list.size());
        ILoggingEvent event = appender.list.get(0);
        String message = event.getFormattedMessage();
        assertTrue(message.contains("POST /api/v1/trainees"));
        assertTrue(message.contains("\"firstName\":\"Nino\""));
        assertTrue(message.contains("status=201"));
        assertTrue(message.contains("\"username\":\"Nino.Beridze\""));
        assertFalse(message.contains("TopSecret99"));
        assertTrue(message.contains("\"password\":\"***\""));
        assertEquals(transactionId, event.getMDCPropertyMap().get("transactionId"));
    }

    @Test
    void failedCallsAreLoggedAsWarnings() throws Exception {
        mvc.perform(get("/api/v1/trainees/Nino.Beridze"));

        assertEquals(1, appender.list.size());
        assertEquals(ch.qos.logback.classic.Level.WARN, appender.list.get(0).getLevel());
        assertTrue(appender.list.get(0).getFormattedMessage().contains("status=401"));
    }

    @Test
    void documentationPagesAreNotLogged() throws Exception {
        mvc.perform(get("/swagger-ui/index.html"));
        mvc.perform(get("/v3/api-docs"));

        assertTrue(appender.list.isEmpty());
    }
}
