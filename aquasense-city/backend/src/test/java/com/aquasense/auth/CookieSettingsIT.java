package com.aquasense.auth;

import com.aquasense.domain.User;
import com.aquasense.domain.enums.Role;
import com.aquasense.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Needs MySQL. Starts the real web server on a random port and inspects the real Set-Cookie headers.
 * Not transactional (a real HTTP call cannot share the test transaction), so it deletes its own user afterwards.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class CookieSettingsIT {

    @Autowired TestRestTemplate rest;
    @Autowired UserAccountService accounts;
    @Autowired UserRepository users;

    private static String cookie(List<String> setCookieHeaders, String name) {
        return setCookieHeaders.stream().filter(c -> c.startsWith(name + "=")).findFirst().orElse(null);
    }

    @Test
    void csrfCookieIsReadableByJsAndSessionCookieIsHttpOnlyAndSameSite() {
        String email = "cookie-" + UUID.randomUUID().toString().substring(0, 8) + "@example.com";
        User user = accounts.createUser(email, "Cookie Tester", "Str0ngPassw0rd", Role.CITIZEN, null);
        try {
            ResponseEntity<Void> csrf = rest.getForEntity("/api/auth/csrf", Void.class);
            assertEquals(204, csrf.getStatusCode().value());
            String xsrf = cookie(csrf.getHeaders().get(HttpHeaders.SET_COOKIE), "XSRF-TOKEN");
            assertNotNull(xsrf, "the server must send an XSRF-TOKEN cookie");
            assertFalse(xsrf.contains("HttpOnly"), "JavaScript must be able to read the CSRF token");
            assertTrue(xsrf.contains("SameSite=Lax"));

            Matcher m = Pattern.compile("XSRF-TOKEN=([^;]+)").matcher(xsrf);
            assertTrue(m.find());
            String token = m.group(1);

            HttpHeaders withCsrf = new HttpHeaders();
            withCsrf.setContentType(MediaType.APPLICATION_JSON);
            withCsrf.add(HttpHeaders.COOKIE, "XSRF-TOKEN=" + token);
            withCsrf.add("X-XSRF-TOKEN", token);
            String body = "{\"email\":\"" + email + "\",\"password\":\"Str0ngPassw0rd\"}";

            ResponseEntity<String> login = rest.exchange("/api/auth/login", HttpMethod.POST,
                    new HttpEntity<>(body, withCsrf), String.class);
            assertEquals(200, login.getStatusCode().value());
            String session = cookie(login.getHeaders().get(HttpHeaders.SET_COOKIE), "AQUASENSE_SESSION");
            assertNotNull(session, "login must set the AQUASENSE_SESSION cookie");
            assertTrue(session.contains("HttpOnly"), "session cookie must be HttpOnly: " + session);
            assertTrue(session.contains("SameSite=Lax"), "session cookie must be SameSite=Lax: " + session);
            assertTrue(session.contains("Path=/"));
            assertFalse(login.getBody().contains("Str0ngPassw0rd"));

            HttpHeaders noCsrf = new HttpHeaders();
            noCsrf.setContentType(MediaType.APPLICATION_JSON);
            ResponseEntity<String> rejected = rest.exchange("/api/auth/login", HttpMethod.POST,
                    new HttpEntity<>(body, noCsrf), String.class);
            assertEquals(403, rejected.getStatusCode().value());
        } finally {
            users.deleteById(user.getId());
        }
    }
}
