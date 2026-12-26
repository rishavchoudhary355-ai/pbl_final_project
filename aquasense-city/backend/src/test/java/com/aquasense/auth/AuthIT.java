package com.aquasense.auth;

import com.aquasense.domain.Alert;
import com.aquasense.domain.City;
import com.aquasense.domain.CitizenReport;
import com.aquasense.domain.DataSourceInfo;
import com.aquasense.domain.Locality;
import com.aquasense.domain.User;
import com.aquasense.domain.enums.AlertCategory;
import com.aquasense.domain.enums.AlertKind;
import com.aquasense.domain.enums.AlertStatus;
import com.aquasense.domain.enums.DataOrigin;
import com.aquasense.domain.enums.ReportCategory;
import com.aquasense.domain.enums.Role;
import com.aquasense.domain.enums.Severity;
import com.aquasense.repository.AlertRepository;
import com.aquasense.repository.CityRepository;
import com.aquasense.repository.CitizenReportRepository;
import com.aquasense.repository.DataSourceInfoRepository;
import com.aquasense.repository.LocalityRepository;
import com.aquasense.repository.UserProfileRepository;
import com.aquasense.repository.UserRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.env.Environment;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Needs MySQL running (database "aquasense_test"). Calls the real controllers through Spring Security
 * with MockMvc. Each test is rolled back afterwards.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class AuthIT {

    private static final String PASSWORD = "Str0ngPassw0rd";
    private static final MediaType JSON = MediaType.APPLICATION_JSON;

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;
    @Autowired Environment env;
    @Autowired PasswordEncoder encoder;
    @Autowired UserAccountService accounts;
    @Autowired UserRepository users;
    @Autowired UserProfileRepository profiles;
    @Autowired CitizenReportRepository reports;
    @Autowired AlertRepository alerts;
    @Autowired CityRepository cities;
    @Autowired LocalityRepository localities;
    @Autowired DataSourceInfoRepository sources;

    // ------------------------------------------------------------ helpers

    private static String email() {
        return "user-" + UUID.randomUUID().toString().substring(0, 8) + "@example.com";
    }

    private String json(Object o) throws Exception {
        return mapper.writeValueAsString(o);
    }

    private User createUser(Role role) {
        return accounts.createUser(email(), "Test User", PASSWORD, role, null);
    }

    private MvcResult attemptLogin(String email, String password) throws Exception {
        return mvc.perform(post("/api/auth/login").with(csrf()).contentType(JSON)
                .content(json(Map.of("email", email, "password", password)))).andReturn();
    }

    private MockHttpSession login(String email, String password) throws Exception {
        MvcResult result = mvc.perform(post("/api/auth/login").with(csrf()).contentType(JSON)
                .content(json(Map.of("email", email, "password", password))))
                .andExpect(status().isOk()).andReturn();
        MockHttpSession session = (MockHttpSession) result.getRequest().getSession(false);
        assertNotNull(session, "login must create a session");
        return session;
    }

    private MockHttpSession loginAs(User user) throws Exception {
        return login(user.getEmail(), PASSWORD);
    }

    private void register(String email, String password) throws Exception {
        mvc.perform(post("/api/auth/register").with(csrf()).contentType(JSON)
                .content(json(Map.of("displayName", "Asha Rao", "email", email, "password", password))));
    }

    // ------------------------------------------------------------ registration

    @Test
    void registrationCreatesACitizenWithABcryptHash() throws Exception {
        String typed = "Asha-" + UUID.randomUUID().toString().substring(0, 8) + "@Example.COM";
        mvc.perform(post("/api/auth/register").with(csrf()).contentType(JSON)
                .content(json(Map.of("displayName", "Asha Rao", "email", typed, "password", PASSWORD))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value(typed.toLowerCase()))
                .andExpect(jsonPath("$.displayName").value("Asha Rao"))
                .andExpect(jsonPath("$.role").value("CITIZEN"))
                .andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(jsonPath("$.passwordHash").doesNotExist())
                .andExpect(content().string(not(containsString(PASSWORD))));

        User saved = users.findByEmailIgnoreCase(typed).orElseThrow();
        assertTrue(saved.getPasswordHash().startsWith("$2"));
        assertTrue(encoder.matches(PASSWORD, saved.getPasswordHash()));
        assertEquals("Asha Rao", profiles.findById(saved.getId()).orElseThrow().getDisplayName());
    }

    @Test
    void registrationCannotCreateAnAdministrator() throws Exception {
        String email = email();
        mvc.perform(post("/api/auth/register").with(csrf()).contentType(JSON)
                .content(json(Map.of("displayName", "Sneaky", "email", email, "password", PASSWORD, "role", "ADMIN"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("CITIZEN"));
        assertEquals(Role.CITIZEN, users.findByEmailIgnoreCase(email).orElseThrow().getRole());
    }

    @Test
    void duplicateEmailIsRejectedEvenWithDifferentCapitalisation() throws Exception {
        String email = email();
        register(email, PASSWORD);
        mvc.perform(post("/api/auth/register").with(csrf()).contentType(JSON)
                .content(json(Map.of("displayName", "Someone Else", "email", email.toUpperCase(), "password", PASSWORD))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("EMAIL_ALREADY_REGISTERED"));
    }

    @Test
    void weakPasswordIsRejectedWithFriendlyMessages() throws Exception {
        mvc.perform(post("/api/auth/register").with(csrf()).contentType(JSON)
                .content(json(Map.of("displayName", "Asha Rao", "email", email(), "password", "short"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.errors").isNotEmpty());
    }

    @Test
    void invalidEmailAndBlankNameAreRejected() throws Exception {
        mvc.perform(post("/api/auth/register").with(csrf()).contentType(JSON)
                .content(json(Map.of("displayName", "", "email", "not-an-email", "password", PASSWORD))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.errors", hasSize(org.hamcrest.Matchers.greaterThanOrEqualTo(2))));
    }

    @Test
    void postWithoutCsrfTokenIsRejected() throws Exception {
        mvc.perform(post("/api/auth/register").contentType(JSON)
                .content(json(Map.of("displayName", "Asha Rao", "email", email(), "password", PASSWORD))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("CSRF_INVALID"));
    }

    // ------------------------------------------------------------ login / logout / sessions

    @Test
    void successfulLoginStartsASessionAndResetsFailureCounter() throws Exception {
        User user = createUser(Role.CITIZEN);
        attemptLogin(user.getEmail(), "Wrong-Passw0rd");
        assertEquals(1, users.findById(user.getId()).orElseThrow().getFailedLoginCount());

        MockHttpSession session = loginAs(user);

        User after = users.findById(user.getId()).orElseThrow();
        assertEquals(0, after.getFailedLoginCount());
        assertNotNull(after.getLastLoginAt());
        mvc.perform(get("/api/auth/me").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(user.getEmail()))
                .andExpect(jsonPath("$.role").value("CITIZEN"));
    }

    @Test
    void wrongPasswordAndUnknownEmailGiveTheSameAnswer() throws Exception {
        User user = createUser(Role.CITIZEN);
        String wrongPassword = attemptLogin(user.getEmail(), "Wrong-Passw0rd").getResponse().getContentAsString();
        String unknownEmail = attemptLogin(email(), PASSWORD).getResponse().getContentAsString();
        assertEquals(401, attemptLogin(user.getEmail(), "Wrong-Passw0rd").getResponse().getStatus());
        assertEquals(wrongPassword, unknownEmail);
        assertTrue(wrongPassword.contains("INVALID_CREDENTIALS"));
    }

    @Test
    void accountIsLockedAfterFiveWrongPasswords() throws Exception {
        User user = createUser(Role.CITIZEN);
        for (int i = 0; i < 5; i++) {
            assertEquals(401, attemptLogin(user.getEmail(), "Wrong-Passw0rd").getResponse().getStatus());
        }
        assertNotNull(users.findById(user.getId()).orElseThrow().getLockedUntil());
        // even the correct password is refused while locked
        assertEquals(423, attemptLogin(user.getEmail(), PASSWORD).getResponse().getStatus());
    }

    @Test
    void logoutEndsTheSession() throws Exception {
        User user = createUser(Role.CITIZEN);
        MockHttpSession session = loginAs(user);

        mvc.perform(post("/api/auth/logout").with(csrf()).session(session)).andExpect(status().isNoContent());

        mvc.perform(get("/api/auth/me").session(session)).andExpect(status().isUnauthorized());
        assertTrue(session.isInvalid());
    }

    /** MockMvc has no clock, so expiry is simulated by invalidating the session, which is what Tomcat does at timeout. */
    @Test
    void expiredSessionIsRejected() throws Exception {
        MockHttpSession session = loginAs(createUser(Role.CITIZEN));
        mvc.perform(get("/api/auth/me").session(session)).andExpect(status().isOk());

        session.invalidate();

        mvc.perform(get("/api/auth/me").session(session))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHENTICATED"));
    }

    @Test
    void sessionCookieAndTimeoutSettingsAreConfigured() {
        assertEquals("30m", env.getProperty("server.servlet.session.timeout"));
        assertEquals("true", env.getProperty("server.servlet.session.cookie.http-only"));
        assertEquals("lax", env.getProperty("server.servlet.session.cookie.same-site"));
        assertEquals("AQUASENSE_SESSION", env.getProperty("server.servlet.session.cookie.name"));
        assertEquals("cookie", env.getProperty("server.servlet.session.tracking-modes"));
    }

    // ------------------------------------------------------------ unauthorized access

    @Test
    void protectedEndpointsRejectAnonymousRequests() throws Exception {
        mvc.perform(get("/api/me")).andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value("UNAUTHENTICATED"));
        mvc.perform(get("/api/me/reports")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/me/alerts")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/users/1/profile")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/admin/users")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/some-future-endpoint")).andExpect(status().isUnauthorized());
        mvc.perform(put("/api/me/profile").with(csrf()).contentType(JSON).content("{}")).andExpect(status().isUnauthorized());
    }

    @Test
    void healthIsPublic() throws Exception {
        // 200 (UP/DEGRADED) is expected; the point is that it is not 401
        mvc.perform(get("/api/health")).andExpect(status().isOk());
    }

    @Test
    void unknownUrlForALoggedInUserIsA404NotA500() throws Exception {
        MockHttpSession session = loginAs(createUser(Role.CITIZEN));
        mvc.perform(get("/api/does-not-exist").session(session))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
    }

    // ------------------------------------------------------------ roles

    @Test
    void citizenCannotUseAdminEndpoints() throws Exception {
        User citizen = createUser(Role.CITIZEN);
        MockHttpSession session = loginAs(citizen);
        mvc.perform(get("/api/admin/users").session(session))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("FORBIDDEN"));
        mvc.perform(patch("/api/admin/users/" + citizen.getId() + "/enabled").with(csrf()).session(session)
                .contentType(JSON).content("{\"enabled\":false}")).andExpect(status().isForbidden());
    }

    @Test
    void adminCanListUsersWithoutSeeingPasswordHashes() throws Exception {
        MockHttpSession session = loginAs(createUser(Role.ADMIN));
        mvc.perform(get("/api/admin/users").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("passwordHash"))))
                .andExpect(content().string(not(containsString("$2a$"))))
                .andExpect(jsonPath("$[0].email").exists());
    }

    @Test
    void adminCanDisableAUserWhichEndsTheirSessionAndBlocksLogin() throws Exception {
        User admin = createUser(Role.ADMIN);
        User citizen = createUser(Role.CITIZEN);
        MockHttpSession citizenSession = loginAs(citizen);
        MockHttpSession adminSession = loginAs(admin);

        mvc.perform(patch("/api/admin/users/" + citizen.getId() + "/enabled").with(csrf()).session(adminSession)
                .contentType(JSON).content("{\"enabled\":false}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.enabled").value(false));

        mvc.perform(get("/api/auth/me").session(citizenSession)).andExpect(status().isUnauthorized());
        assertEquals(401, attemptLogin(citizen.getEmail(), PASSWORD).getResponse().getStatus());
    }

    @Test
    void adminCannotDisableTheirOwnAccount() throws Exception {
        User admin = createUser(Role.ADMIN);
        mvc.perform(patch("/api/admin/users/" + admin.getId() + "/enabled").with(csrf()).session(loginAs(admin))
                .contentType(JSON).content("{\"enabled\":false}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("CANNOT_DISABLE_SELF"));
    }

    // ------------------------------------------------------------ private data

    @Test
    void aUserCannotReadAnotherUsersProfileButAdminAndOwnerCan() throws Exception {
        User a = createUser(Role.CITIZEN);
        User b = createUser(Role.CITIZEN);
        User admin = createUser(Role.ADMIN);

        mvc.perform(get("/api/users/" + b.getId() + "/profile").session(loginAs(a)))
                .andExpect(status().isForbidden())
                .andExpect(content().string(not(containsString(b.getEmail()))));
        mvc.perform(get("/api/users/" + a.getId() + "/profile").session(loginAs(a)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.email").value(a.getEmail()));
        mvc.perform(get("/api/users/" + b.getId() + "/profile").session(loginAs(admin)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.email").value(b.getEmail()));
    }

    @Test
    void meEndpointsIgnoreAnyUserIdSuppliedByTheClient() throws Exception {
        User a = createUser(Role.CITIZEN);
        User b = createUser(Role.CITIZEN);
        saveReport(a, "A's report");
        saveReport(b, "B's report");

        mvc.perform(get("/api/me/reports").param("userId", String.valueOf(b.getId())).session(loginAs(a)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].description").value("A's report"));
        mvc.perform(get("/api/me").param("id", String.valueOf(b.getId())).session(loginAs(a)))
                .andExpect(jsonPath("$.email").value(a.getEmail()));
    }

    @Test
    void anotherUsersAccountCannotBeChangedThroughTheProfileEndpoint() throws Exception {
        User a = createUser(Role.CITIZEN);
        User b = createUser(Role.CITIZEN);
        // the body may contain an id, but it is never used: the update applies to the logged-in user only
        mvc.perform(put("/api/me/profile").with(csrf()).session(loginAs(a)).contentType(JSON)
                .content(json(Map.of("displayName", "Changed Name", "id", b.getId(), "userId", b.getId()))))
                .andExpect(status().isOk());
        assertEquals("Changed Name", profiles.findById(a.getId()).orElseThrow().getDisplayName());
        assertEquals("Test User", profiles.findById(b.getId()).orElseThrow().getDisplayName());
    }

    // ------------------------------------------------------------ profile

    @Test
    void profileCanBeUpdatedAndEmailAndRoleStayTheSame() throws Exception {
        User user = createUser(Role.CITIZEN);
        Locality locality = newLocality();
        mvc.perform(put("/api/me/profile").with(csrf()).session(loginAs(user)).contentType(JSON)
                .content(json(Map.of("displayName", "  New Name ", "bio", "Lives near the lake",
                        "preferredLocalityId", locality.getId(), "alertEmailEnabled", true,
                        "alertMinSeverity", "HIGH", "email", "hacker@example.com", "role", "ADMIN"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.displayName").value("New Name"))
                .andExpect(jsonPath("$.preferredLocality.name").value(locality.getName()))
                .andExpect(jsonPath("$.alertMinSeverity").value("HIGH"))
                .andExpect(jsonPath("$.email").value(user.getEmail()))
                .andExpect(jsonPath("$.role").value("CITIZEN"));
        assertEquals(user.getEmail(), users.findById(user.getId()).orElseThrow().getEmail());
    }

    @Test
    void profileUpdateValidatesInput() throws Exception {
        MockHttpSession session = loginAs(createUser(Role.CITIZEN));
        mvc.perform(put("/api/me/profile").with(csrf()).session(session).contentType(JSON)
                .content("{\"displayName\":\"\"}")).andExpect(status().isBadRequest());
        mvc.perform(put("/api/me/profile").with(csrf()).session(session).contentType(JSON)
                .content("{\"displayName\":\"<script>alert(1)</script>\"}")).andExpect(status().isBadRequest());
        mvc.perform(put("/api/me/profile").with(csrf()).session(session).contentType(JSON)
                .content("{\"displayName\":\"Valid Name\",\"preferredLocalityId\":999999999}"))
                .andExpect(status().isBadRequest());
        mvc.perform(put("/api/me/profile").with(csrf()).session(session).contentType(JSON)
                .content("{\"displayName\":\"Valid Name\",\"alertMinSeverity\":\"NOPE\"}"))
                .andExpect(status().isBadRequest());
    }

    // ------------------------------------------------------------ password change

    @Test
    void passwordChangeNeedsTheCurrentPasswordAndAStrongNewOne() throws Exception {
        MockHttpSession session = loginAs(createUser(Role.CITIZEN));
        mvc.perform(post("/api/me/password").with(csrf()).session(session).contentType(JSON)
                .content(json(Map.of("currentPassword", "Wrong-Passw0rd", "newPassword", "N3wStr0ngPassw0rd"))))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("CURRENT_PASSWORD_INCORRECT"));
        mvc.perform(post("/api/me/password").with(csrf()).session(session).contentType(JSON)
                .content(json(Map.of("currentPassword", PASSWORD, "newPassword", "weak"))))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
        mvc.perform(post("/api/me/password").with(csrf()).session(session).contentType(JSON)
                .content(json(Map.of("currentPassword", PASSWORD, "newPassword", PASSWORD))))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @Test
    void passwordChangeWorksAndEndsOtherSessions() throws Exception {
        User user = createUser(Role.CITIZEN);
        MockHttpSession otherBrowser = loginAs(user);
        MockHttpSession thisBrowser = loginAs(user);

        mvc.perform(post("/api/me/password").with(csrf()).session(thisBrowser).contentType(JSON)
                .content(json(Map.of("currentPassword", PASSWORD, "newPassword", "N3wStr0ngPassw0rd"))))
                .andExpect(status().isNoContent());

        mvc.perform(get("/api/auth/me").session(thisBrowser)).andExpect(status().isOk());
        mvc.perform(get("/api/auth/me").session(otherBrowser)).andExpect(status().isUnauthorized());
        assertEquals(401, attemptLogin(user.getEmail(), PASSWORD).getResponse().getStatus());
        assertEquals(200, attemptLogin(user.getEmail(), "N3wStr0ngPassw0rd").getResponse().getStatus());
        assertTrue(encoder.matches("N3wStr0ngPassw0rd", users.findById(user.getId()).orElseThrow().getPasswordHash()));
    }

    // ------------------------------------------------------------ my alerts

    @Test
    void myAlertsContainsOnlyAlertsRelevantToTheUser() throws Exception {
        User a = createUser(Role.CITIZEN);
        User b = createUser(Role.CITIZEN);
        Locality mine = newLocality();
        Locality other = newLocality();
        MockHttpSession session = loginAs(a);
        mvc.perform(put("/api/me/profile").with(csrf()).session(session).contentType(JSON)
                .content(json(Map.of("displayName", "Test User", "preferredLocalityId", mine.getId(),
                        "alertMinSeverity", "MODERATE")))).andExpect(status().isOk());

        CitizenReport report = saveReport(a, "Flooded underpass");
        saveAlert("linked-to-my-report", Severity.LOW, AlertStatus.ACTIVE, null, report);
        saveAlert("my-locality-severe", Severity.SEVERE, AlertStatus.ACTIVE, mine, null);
        saveAlert("my-locality-too-low", Severity.LOW, AlertStatus.ACTIVE, mine, null);
        saveAlert("other-locality", Severity.SEVERE, AlertStatus.ACTIVE, other, null);
        saveAlert("my-locality-resolved", Severity.SEVERE, AlertStatus.RESOLVED, mine, null);

        mvc.perform(get("/api/me/alerts").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].title", containsInAnyOrder("linked-to-my-report", "my-locality-severe")))
                .andExpect(jsonPath("$[0].alertKind").value("DEMO"));
        mvc.perform(get("/api/me/alerts").session(loginAs(b))).andExpect(jsonPath("$", empty()));
    }

    // ------------------------------------------------------------ test data helpers

    private CitizenReport saveReport(User owner, String description) {
        CitizenReport r = new CitizenReport();
        r.setUser(owner);
        r.setCategory(ReportCategory.FLOOD);
        r.setDescription(description);
        return reports.saveAndFlush(r);
    }

    private Locality newLocality() {
        DataSourceInfo source = new DataSourceInfo();
        source.setCode("t-" + UUID.randomUUID().toString().substring(0, 8));
        source.setName("Test source");
        source.setDataOrigin(DataOrigin.SYNTHETIC_DEMO);
        sources.save(source);
        City city = new City();
        city.setCode("t-" + UUID.randomUUID().toString().substring(0, 8));
        city.setName("Test City");
        city.setState("Karnataka");
        city.setCenterLatitude(new BigDecimal("12.971599"));
        city.setCenterLongitude(new BigDecimal("77.594566"));
        cities.save(city);
        Locality l = new Locality();
        l.setCity(city);
        l.setCode("t-" + UUID.randomUUID().toString().substring(0, 8));
        l.setName("Test Locality " + UUID.randomUUID().toString().substring(0, 4));
        l.setLatitude(new BigDecimal("12.969800"));
        l.setLongitude(new BigDecimal("77.749900"));
        l.setDataOrigin(DataOrigin.SYNTHETIC_DEMO);
        l.setDataSource(source);
        return localities.save(l);
    }

    private void saveAlert(String title, Severity severity, AlertStatus status, Locality locality, CitizenReport report) {
        Alert alert = new Alert();
        alert.setCategory(AlertCategory.FLOOD_WARNING);
        alert.setAlertKind(AlertKind.DEMO);
        alert.setTitle(title);
        alert.setDescription("Demonstration alert for tests");
        alert.setSeverity(severity);
        alert.setStatus(status);
        alert.setLocality(locality);
        alert.setRelatedReport(report);
        alert.setSourceLabel("Test data");
        alerts.saveAndFlush(alert);
    }
}
