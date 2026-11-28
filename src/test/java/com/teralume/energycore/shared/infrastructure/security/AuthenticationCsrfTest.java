package com.teralume.energycore.shared.infrastructure.security;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.ActiveProfiles;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.junit.jupiter.api.Assertions.assertEquals;

@ActiveProfiles("test")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class AuthenticationCsrfTest {
    @LocalServerPort
    private int port;

    private final HttpClient client = HttpClient.newHttpClient();

    @Test
    void browserFormWithCookiesRequiresCsrfToken() throws Exception {
        assertEquals(403, postSignOut("application/x-www-form-urlencoded", true));
    }

    @Test
    void jsonAndStatelessClientsCanUseThePublicSignOutContract() throws Exception {
        assertEquals(200, postSignOut("application/json; charset=UTF-8", true));
        assertEquals(200, postSignOut("application/x-www-form-urlencoded", false));
    }

    private int postSignOut(String contentType, boolean withCookie) throws Exception {
        var request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/v1/auth/sign-out"))
                .header("Content-Type", contentType)
                .POST(HttpRequest.BodyPublishers.noBody());
        if (withCookie) {
            request.header("Cookie", "preference=test");
        }
        return client.send(request.build(), HttpResponse.BodyHandlers.discarding()).statusCode();
    }
}
