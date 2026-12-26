package com.aquasense.ml;

import com.aquasense.auth.UserAccountService;
import com.aquasense.domain.User;
import com.aquasense.domain.enums.Role;
import com.aquasense.ml.dto.DemandPredictResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Needs MySQL. Real controllers, security and database; only the Python service is mocked. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class DemandForecastIT {

    private static final String PASSWORD = "Str0ngPassw0rd";

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;
    @Autowired UserAccountService accounts;
    @Autowired EntityManager em;
    @MockBean MlClient mlClient;

    private User user;
    private MockHttpSession session;

    @BeforeEach
    void signIn() throws Exception {
        String email = "ml-" + UUID.randomUUID().toString().substring(0, 8) + "@example.com";
        user = accounts.createUser(email, "Test User", PASSWORD, Role.CITIZEN, null);
        session = (MockHttpSession) mvc.perform(post("/api/auth/login").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of("email", email, "password", PASSWORD))))
                .andExpect(status().isOk()).andReturn().getRequest().getSession(false);
    }

    private ResultActions predict() throws Exception {
        return mvc.perform(post("/api/ml/demand/predict").session(session).with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"localityCode\":\"whitefield\",\"targetDate\":\"2026-12-30\",\"populationEstimate\":210000}"));
    }

    private long savedRows() {
        return em.createQuery("select count(p) from MlPrediction p where p.requestedBy.id = :id", Long.class)
                .setParameter("id", user.getId()).getSingleResult();
    }

    @Test
    void successfulForecastIsSaved() throws Exception {
        when(mlClient.predictDemand(any())).thenReturn(new DemandPredictResponse(21.5, "RidgeRegression",
                "it-" + UUID.randomUUID().toString().substring(0, 8), Instant.now(), "ML_PREDICTION", null,
                Map.of("mae", 0.5), List.of(), "note", "SYNTHETIC_DEMO", Instant.now()));

        predict().andExpect(status().isOk()).andExpect(jsonPath("$.predictedDemandMl").value(21.5));

        assertEquals(1, savedRows());
    }

    @Test
    void unreachableServiceIs503AndSavesNothing() throws Exception {
        when(mlClient.predictDemand(any())).thenThrow(new MlServiceUnavailableException("down", null));

        predict().andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.code").value("ML_SERVICE_UNAVAILABLE"));

        assertEquals(0, savedRows());
    }

    @Test
    void wrongMlKeyIs502AndKeepsTheUserSignedIn() throws Exception {
        when(mlClient.predictDemand(any()))
                .thenThrow(new MlServiceException(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "bad key"));

        predict().andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.code").value("ML_SERVICE_MISCONFIGURED"));

        mvc.perform(get("/api/auth/me").session(session)).andExpect(status().isOk());
    }

    @Test
    void localitiesCarrySampleSourceAndDate() throws Exception {
        mvc.perform(get("/api/localities").session(session)).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(12))
                .andExpect(jsonPath("$[0].dataOrigin").value("SYNTHETIC_DEMO"))
                .andExpect(jsonPath("$[0].sourceDate").value("2026-12-25"));
    }
}
